package com.minepilot.oreminer;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.Safety;
import com.minepilot.core.SessionStats;
import com.minepilot.toolmanager.ToolManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * Calm ore-dig: one sticky block at a time, smooth look, walk only
 * when the way is open. Search runs only when there is no target.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final int STUCK_TICKS = 80;
	private static final int IDLE_SCAN_TICKS = 12;
	private static final int MAX_VISITED = 4096;
	private static final float LOOK_STEP = 14.0F;

	private static BlockPos target;
	private static BlockPos digPos;
	private static OreType targetType;
	private static final Set<Long> visited = new HashSet<>();
	private static final Queue<BlockPos> vein = new ArrayDeque<>();
	private static int idleTicks;
	private static int stuckTicks;
	private static int toolTicks;
	private static boolean owningAttack;
	private static boolean owningMove;

	private OreMiner() {
	}

	public static void tick(Minecraft mc, boolean allow) {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!allow || !config.oreMinerEnabled) {
			release(mc);
			return;
		}

		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null || mc.gui.screen() != null) {
			release(mc);
			return;
		}
		if (player.isDeadOrDying()) {
			stop(mc, "minepilot.notify.death", true);
			return;
		}
		if (player.getHealth() <= 3.0F) {
			release(mc);
			return;
		}

		if (digPos != null && level.getBlockState(digPos).isAir()) {
			digPos = null;
			stuckTicks = 0;
		}
		if (target != null && level.getBlockState(target).isAir()) {
			SessionStats.mined(target);
			visited.add(target.asLong());
			enqueueVein(level, target, config);
			target = null;
			targetType = null;
			digPos = null;
			stuckTicks = 0;
		}

		if (target == null || !isStillValid(level, target)) {
			idleTicks++;
			if (target != null) {
				visited.add(target.asLong());
				target = null;
				digPos = null;
			}
			if (idleTicks == 1 || idleTicks % IDLE_SCAN_TICKS == 0) {
				selectTarget(player, level, config);
			}
			if (target == null) {
				release(mc);
				if (config.stopWhenNoTargets && idleTicks > 80) {
					stop(mc, "minepilot.notify.no_target", true);
				}
				return;
			}
		}
		idleTicks = 0;

		if (digPos == null || !Safety.isBreakable(level, digPos) || distanceTo(player, digPos) > REACH + 0.6) {
			digPos = chooseDigBlock(player, level, target);
		}

		BlockPos aim = digPos != null ? digPos : target;
		if (++toolTicks >= 15) {
			toolTicks = 0;
			if (digPos != null && !ToolManager.ensureReady(mc, level.getBlockState(digPos))) {
				stop(mc, "minepilot.notify.no_tool", true);
				return;
			}
		}

		smoothLook(player, aim);

		boolean mining = digPos != null && distanceTo(player, digPos) <= REACH;
		if (mining) {
			mc.options.keyAttack.setDown(true);
			owningAttack = true;
			releaseMovement(mc);
			if (++stuckTicks > STUCK_TICKS) {
				abandonTarget();
			}
			return;
		}

		if (owningAttack) {
			mc.options.keyAttack.setDown(false);
			owningAttack = false;
		}

		if (walkIfClear(mc, player, level, aim)) {
			stuckTicks = 0;
		} else {
			digPos = chooseDigBlock(player, level, target);
			if (++stuckTicks > STUCK_TICKS) {
				abandonTarget();
			}
		}
	}

	public static void release(Minecraft mc) {
		if (owningAttack) {
			mc.options.keyAttack.setDown(false);
			owningAttack = false;
		}
		releaseMovement(mc);
	}

	public static void reset() {
		target = null;
		targetType = null;
		digPos = null;
		vein.clear();
		visited.clear();
		idleTicks = 0;
		stuckTicks = 0;
		toolTicks = 0;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && target != null;
	}

	public static String targetLabel() {
		if (target == null) {
			return "Searching…";
		}
		String type = targetType == null ? "Ore" : net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static String modeLabel() {
		if (target == null) {
			return "Searching";
		}
		return owningAttack ? "Mining" : "Walking";
	}

	public static BlockPos currentTarget() {
		return target;
	}

	private static void stop(Minecraft mc, String key, boolean disable) {
		release(mc);
		reset();
		if (disable) {
			MinePilotConfig.INSTANCE.oreMinerEnabled = false;
			MinePilotConfig.save();
		}
		AutomationController.notify(mc, key);
	}

	private static void abandonTarget() {
		if (target != null) {
			visited.add(target.asLong());
		}
		target = null;
		targetType = null;
		digPos = null;
		stuckTicks = 0;
	}

	private static boolean isStillValid(ClientLevel level, BlockPos pos) {
		OreType type = OreType.of(level.getBlockState(pos));
		return type != null && MinePilotConfig.INSTANCE.isOreEnabled(type);
	}

	private static void enqueueVein(ClientLevel level, BlockPos origin, MinePilotConfig config) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dy == 0 && dz == 0) {
						continue;
					}
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (visited.contains(cursor.asLong())) {
						continue;
					}
					OreType type = OreType.of(level.getBlockState(cursor));
					if (type != null && config.isOreEnabled(type)) {
						vein.add(cursor.immutable());
					}
				}
			}
		}
	}

	private static void selectTarget(LocalPlayer player, ClientLevel level, MinePilotConfig config) {
		while (!vein.isEmpty()) {
			BlockPos next = vein.poll();
			if (next != null && isStillValid(level, next) && !visited.contains(next.asLong())) {
				target = next;
				targetType = OreType.of(level.getBlockState(next));
				return;
			}
		}

		BlockPos origin = player.blockPosition();
		int radius = config.searchRadius;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int minY = level.getMinY() + 1;
		int maxY = level.getMaxY() - 1;

		// Expanding shells, closer Y first so it prefers walking over climbing.
		for (int r = 1; r <= radius; r++) {
			for (int ady = 0; ady <= r; ady++) {
				int dyLo = ady == 0 ? 0 : -ady;
				int dyHi = ady;
				for (int dy = dyLo; dy <= dyHi; dy += (ady == 0 ? 1 : 2 * ady)) {
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							if (Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz)) != r) {
								continue;
							}
							int y = origin.getY() + dy;
							if (y < minY || y > maxY) {
								continue;
							}
							cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
							if (visited.contains(cursor.asLong())) {
								continue;
							}
							BlockState state = level.getBlockState(cursor);
							if (state.isAir()) {
								continue;
							}
							OreType type = OreType.of(state);
							if (type == null || !config.isOreEnabled(type)) {
								continue;
							}
							target = cursor.immutable();
							targetType = type;
							if (visited.size() > MAX_VISITED) {
								visited.clear();
							}
							return;
						}
					}
				}
			}
		}

		visited.clear();
		target = null;
		targetType = null;
	}

	private static BlockPos chooseDigBlock(LocalPlayer player, ClientLevel level, BlockPos ore) {
		if (distanceTo(player, ore) <= REACH && lineOfSight(player, level, ore) && Safety.isBreakable(level, ore)) {
			return ore;
		}

		HitResult hit = level.clip(new ClipContext(
			player.getEyePosition(),
			Vec3.atCenterOf(ore),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (Safety.isBreakable(level, pos) && distanceTo(player, pos) <= REACH) {
				return pos;
			}
		}

		BlockPos feet = player.blockPosition();
		int dx = Integer.compare(ore.getX(), feet.getX());
		int dz = Integer.compare(ore.getZ(), feet.getZ());
		BlockPos step = Math.abs(ore.getX() - feet.getX()) >= Math.abs(ore.getZ() - feet.getZ())
			? feet.offset(dx, 0, 0)
			: feet.offset(0, 0, dz);
		BlockPos head = step.above();
		if (Safety.isBreakable(level, head) && distanceTo(player, head) <= REACH) {
			return head;
		}
		if (Safety.isBreakable(level, step) && distanceTo(player, step) <= REACH && !Safety.isDropAhead(level, feet, step)) {
			return step;
		}
		return null;
	}

	private static double distanceTo(LocalPlayer player, BlockPos pos) {
		return player.getEyePosition().distanceTo(Vec3.atCenterOf(pos));
	}

	private static boolean lineOfSight(LocalPlayer player, ClientLevel level, BlockPos pos) {
		HitResult hit = level.clip(new ClipContext(
			player.getEyePosition(),
			Vec3.atCenterOf(pos),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		if (hit.getType() == HitResult.Type.MISS) {
			return true;
		}
		return hit instanceof BlockHitResult block && block.getBlockPos().equals(pos);
	}

	private static void smoothLook(LocalPlayer player, BlockPos pos) {
		Vec3 eyes = player.getEyePosition();
		Vec3 dest = Vec3.atCenterOf(pos);
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		player.setYRot(player.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - player.getYRot()), -LOOK_STEP, LOOK_STEP));
		player.setXRot(Mth.clamp(player.getXRot() + Mth.clamp(Mth.wrapDegrees(pitch - player.getXRot()), -LOOK_STEP, LOOK_STEP), -90.0F, 90.0F));
		player.yRotO = player.getYRot();
		player.xRotO = player.getXRot();
	}

	private static boolean walkIfClear(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos aim) {
		BlockPos feet = player.blockPosition();
		Direction facing = player.getDirection();
		BlockPos ahead = feet.relative(facing);
		if (Safety.cellUnsafe(level, ahead) || Safety.isDropAhead(level, feet, ahead)) {
			releaseMovement(mc);
			return false;
		}
		boolean blocked = Safety.isSolid(level, ahead) || Safety.isSolid(level, ahead.above());
		if (blocked) {
			releaseMovement(mc);
			return false;
		}
		mc.options.keyUp.setDown(true);
		owningMove = true;
		boolean step = Safety.isSolid(level, ahead) && !Safety.isSolid(level, ahead.above());
		mc.options.keyJump.setDown(step && player.onGround() || (aim.getY() > feet.getY() + 1 && player.onGround()));
		mc.options.keySprint.setDown(false);
		return true;
	}

	private static void releaseMovement(Minecraft mc) {
		if (!owningMove) {
			return;
		}
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
		mc.options.keySprint.setDown(false);
		owningMove = false;
	}
}
