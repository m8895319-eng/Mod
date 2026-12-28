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
 * Dedicated ore-dig mode: finds selected ores, digs a 1×2 tunnel toward
 * them, mines the vein, then looks for the next deposit.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final int STUCK_TICKS = 70;
	private static final int SCAN_INTERVAL = 6;
	private static final int MAX_VISITED = 4096;

	private static BlockPos target;
	private static BlockPos digPos;
	private static OreType targetType;
	private static final Set<Long> visited = new HashSet<>();
	private static final Queue<BlockPos> vein = new ArrayDeque<>();
	private static int scanCooldown;
	private static int stuckTicks;
	private static BlockPos stuckAt;
	private static boolean owningAttack;
	private static boolean owningMove;
	private static int idleTicks;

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
		if (player.getHealth() <= 4.0F || Safety.areaUnsafe(level, player.blockPosition(), 1)) {
			stop(mc, "minepilot.notify.danger", true);
			return;
		}

		if (target != null && level.getBlockState(target).isAir()) {
			SessionStats.mined(target);
			visited.add(target.asLong());
			enqueueVein(level, target, config);
			clearTargetKeepVein();
		}

		if (scanCooldown <= 0 || target == null || !isStillValid(level, target)) {
			scanCooldown = SCAN_INTERVAL;
			selectTarget(player, level, config);
		} else {
			scanCooldown--;
		}

		if (target == null) {
			release(mc);
			idleTicks++;
			if (config.stopWhenNoTargets && idleTicks > 40) {
				stop(mc, "minepilot.notify.no_target", true);
			}
			return;
		}
		idleTicks = 0;

		digPos = chooseDigBlock(player, level, target);
		BlockPos aim = digPos != null ? digPos : target;
		BlockState aimState = level.getBlockState(aim);

		if (digPos != null && !ToolManager.ensureReady(mc, aimState)) {
			stop(mc, "minepilot.notify.no_tool", true);
			return;
		}

		lookAt(player, aim, true);

		if (digPos != null && distanceTo(player, digPos) <= REACH) {
			releaseMovement(mc);
			mc.options.keyAttack.setDown(true);
			owningAttack = true;
			noteProgress(digPos);
		} else if (walkTowards(mc, player, level, aim)) {
			if (owningAttack) {
				mc.options.keyAttack.setDown(false);
				owningAttack = false;
			}
			noteProgress(player.blockPosition());
		} else {
			abandonTarget();
		}

		if (stuckTicks > STUCK_TICKS) {
			abandonTarget();
		}
	}

	public static void release(Minecraft mc) {
		if (owningAttack) {
			mc.options.keyAttack.setDown(false);
			owningAttack = false;
		}
		releaseMovement(mc);
		digPos = null;
	}

	public static void reset() {
		clearTargetKeepVein();
		vein.clear();
		visited.clear();
		scanCooldown = 0;
		idleTicks = 0;
		digPos = null;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && target != null;
	}

	public static String targetLabel() {
		if (target == null) {
			return "No ore";
		}
		String type = targetType == null ? "Ore" : net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		if (digPos != null && !digPos.equals(target)) {
			return "Dig → " + type;
		}
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static String modeLabel() {
		if (target == null) {
			return "Searching ores";
		}
		if (digPos != null && !digPos.equals(target)) {
			return "Tunneling";
		}
		return "Mining ore";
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
		clearTargetKeepVein();
	}

	private static void clearTargetKeepVein() {
		target = null;
		targetType = null;
		digPos = null;
		stuckTicks = 0;
		stuckAt = null;
	}

	private static boolean isStillValid(ClientLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		OreType type = OreType.of(state);
		return type != null && MinePilotConfig.INSTANCE.isOreEnabled(type);
	}

	private static boolean isSelectedOre(ClientLevel level, BlockPos pos, MinePilotConfig config) {
		OreType type = OreType.of(level.getBlockState(pos));
		return type != null && config.isOreEnabled(type);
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
					long packed = cursor.asLong();
					if (visited.contains(packed)) {
						continue;
					}
					if (isSelectedOre(level, cursor, config) && !Safety.areaUnsafe(level, cursor, 1)) {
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
		BlockPos best = null;
		OreType bestType = null;
		double bestScore = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int minY = level.getMinY();
		int maxY = level.getMaxY();

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					int y = origin.getY() + dy;
					if (y < minY + 1 || y > maxY - 1) {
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
					if (Safety.areaUnsafe(level, cursor, 1)) {
						continue;
					}
					double distSq = player.position().distanceToSqr(Vec3.atCenterOf(cursor));
					double score = distSq + Math.abs(dy) * 0.6;
					if (score < bestScore) {
						bestScore = score;
						best = cursor.immutable();
						bestType = type;
					}
				}
			}
		}

		if (visited.size() > MAX_VISITED) {
			visited.clear();
		}
		target = best;
		targetType = bestType;
	}

	/**
	 * Next block to break: the ore itself if visible, otherwise the first
	 * solid block on the way, or the 1×2 tunnel cell in front of the player.
	 */
	private static BlockPos chooseDigBlock(LocalPlayer player, ClientLevel level, BlockPos ore) {
		if (distanceTo(player, ore) <= REACH && lineOfSight(player, level, ore) && Safety.isBreakable(level, ore)) {
			return ore;
		}

		Vec3 from = player.getEyePosition();
		Vec3 to = Vec3.atCenterOf(ore);
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (Safety.isBreakable(level, pos) && distanceTo(player, pos) <= REACH && !Safety.areaUnsafe(level, pos, 1)) {
				return pos;
			}
		}

		BlockPos feet = player.blockPosition();
		BlockPos step = stepTowards(feet, ore);
		BlockPos head = step.above();
		if (Safety.isBreakable(level, head) && distanceTo(player, head) <= REACH && !Safety.areaUnsafe(level, head, 1)) {
			return head;
		}
		if (Safety.isBreakable(level, step) && distanceTo(player, step) <= REACH && !Safety.isDropAhead(level, feet, step) && !Safety.areaUnsafe(level, step, 1)) {
			return step;
		}

		int dy = ore.getY() - feet.getY();
		if (dy >= 2) {
			BlockPos ceiling = feet.above(2);
			if (Safety.isBreakable(level, ceiling) && distanceTo(player, ceiling) <= REACH) {
				return ceiling;
			}
		}
		if (dy <= -1) {
			BlockPos floor = feet.below();
			if (Safety.isBreakable(level, floor) && !level.getBlockState(floor.below()).isAir() && distanceTo(player, floor) <= REACH) {
				return floor;
			}
		}
		return null;
	}

	private static BlockPos stepTowards(BlockPos from, BlockPos to) {
		int dx = Integer.compare(to.getX(), from.getX());
		int dy = Integer.compare(to.getY(), from.getY());
		int dz = Integer.compare(to.getZ(), from.getZ());
		int ax = Math.abs(to.getX() - from.getX());
		int ay = Math.abs(to.getY() - from.getY());
		int az = Math.abs(to.getZ() - from.getZ());
		if (ax >= az && ax >= ay) {
			return from.offset(dx, 0, 0);
		}
		if (az >= ax && az >= ay) {
			return from.offset(0, 0, dz);
		}
		return from.offset(0, dy, 0);
	}

	private static double distanceTo(LocalPlayer player, BlockPos pos) {
		return player.getEyePosition().distanceTo(Vec3.atCenterOf(pos));
	}

	private static boolean lineOfSight(LocalPlayer player, ClientLevel level, BlockPos pos) {
		Vec3 from = player.getEyePosition();
		Vec3 to = Vec3.atCenterOf(pos);
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.MISS) {
			return true;
		}
		return hit instanceof BlockHitResult block && block.getBlockPos().equals(pos);
	}

	private static void lookAt(LocalPlayer player, BlockPos pos, boolean snap) {
		Vec3 eyes = player.getEyePosition();
		Vec3 dest = Vec3.atCenterOf(pos);
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		float step = snap ? 90.0F : 18.0F;
		player.setYRot(smoothAngle(player.getYRot(), yaw, step));
		player.setXRot(Mth.clamp(smoothAngle(player.getXRot(), pitch, step), -90.0F, 90.0F));
		player.yRotO = player.getYRot();
		player.xRotO = player.getXRot();
	}

	private static float smoothAngle(float from, float to, float maxStep) {
		return from + Mth.clamp(Mth.wrapDegrees(to - from), -maxStep, maxStep);
	}

	private static boolean walkTowards(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos pos) {
		BlockPos feet = player.blockPosition();
		BlockPos ahead = stepTowards(feet, pos);
		if (ahead.equals(feet)) {
			ahead = feet.relative(player.getDirection());
		}
		if (Safety.isDropAhead(level, feet, ahead) || Safety.areaUnsafe(level, ahead, 1)) {
			return false;
		}
		if (Safety.isSolid(level, ahead) || Safety.isSolid(level, ahead.above())) {
			return Safety.isBreakable(level, ahead) || Safety.isBreakable(level, ahead.above());
		}
		mc.options.keyUp.setDown(true);
		owningMove = true;
		boolean up = pos.getY() > feet.getY() && player.onGround();
		mc.options.keyJump.setDown(up);
		return true;
	}

	private static void noteProgress(BlockPos at) {
		if (stuckAt != null && stuckAt.equals(at)) {
			stuckTicks++;
		} else {
			stuckAt = at.immutable();
			stuckTicks = 0;
		}
	}

	private static void releaseMovement(Minecraft mc) {
		if (!owningMove) {
			return;
		}
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
		owningMove = false;
	}
}
