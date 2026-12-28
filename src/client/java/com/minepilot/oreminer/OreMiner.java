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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * Walks on its own, mines while moving, and tunnels a 1×2 path to ores.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final int STUCK_TICKS = 55;
	private static final int SCAN_INTERVAL = 4;
	private static final int MAX_VISITED = 4096;

	private static BlockPos target;
	private static BlockPos digPos;
	private static OreType targetType;
	private static final Set<Long> visited = new HashSet<>();
	private static final Queue<BlockPos> vein = new ArrayDeque<>();
	private static int scanCooldown;
	private static int stuckTicks;
	private static BlockPos stuckAt;
	private static int strafeTicks;
	private static int strafeSign = 1;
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
		if (player.getHealth() <= 3.0F || standingInLava(level, player)) {
			release(mc);
			abandonTarget();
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
			if (config.stopWhenNoTargets && idleTicks > 60) {
				stop(mc, "minepilot.notify.no_target", true);
			}
			return;
		}
		idleTicks = 0;

		digPos = chooseDigBlock(player, level, target);
		if (digPos != null && isStillValid(level, digPos) && !digPos.equals(target)) {
			target = digPos;
			targetType = OreType.of(level.getBlockState(digPos));
		}

		BlockPos aim = digPos != null ? digPos : target;
		if (digPos != null && !ToolManager.ensureReady(mc, level.getBlockState(digPos))) {
			stop(mc, "minepilot.notify.no_tool", true);
			return;
		}

		lookAt(player, aim);

		boolean mining = digPos != null && distanceTo(player, digPos) <= REACH;
		if (mining) {
			mc.options.keyAttack.setDown(true);
			owningAttack = true;
			noteProgress(digPos);
		} else if (owningAttack) {
			mc.options.keyAttack.setDown(false);
			owningAttack = false;
		}

		boolean moving = drive(mc, player, level, aim, mining);
		if (!mining) {
			noteProgress(player.blockPosition());
		}
		if (!moving && !mining) {
			if (++stuckTicks > 12) {
				strafeTicks = 12;
				strafeSign = -strafeSign;
			}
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
		strafeTicks = 0;
		digPos = null;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && target != null;
	}

	public static String targetLabel() {
		if (target == null) {
			return "Searching…";
		}
		String type = targetType == null ? "Ore" : net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		if (digPos != null && !digPos.equals(target)) {
			return "Path → " + type;
		}
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static String modeLabel() {
		if (target == null) {
			return "Searching ores";
		}
		if (digPos != null && !digPos.equals(target)) {
			return "Walking + digging";
		}
		return "Walking + mining";
	}

	public static BlockPos currentTarget() {
		return target;
	}

	private static boolean standingInLava(ClientLevel level, LocalPlayer player) {
		return level.getFluidState(player.blockPosition()).is(net.minecraft.tags.FluidTags.LAVA)
			|| level.getFluidState(BlockPos.containing(player.getX(), player.getY() + 0.3, player.getZ())).is(net.minecraft.tags.FluidTags.LAVA);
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
					if (visited.contains(cursor.asLong())) {
						continue;
					}
					if (isSelectedOre(level, cursor, config)) {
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
		Vec3 eyes = player.getEyePosition();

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
					double distSq = eyes.distanceToSqr(Vec3.atCenterOf(cursor));
					double score = distSq + Math.abs(dy) * 0.35;
					if (isExposed(level, cursor)) {
						score -= 8.0;
					}
					if (distSq <= REACH * REACH) {
						score -= 12.0;
					}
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

	private static boolean isExposed(ClientLevel level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (!Safety.isSolid(level, pos.relative(direction))) {
				return true;
			}
		}
		return false;
	}

	private static BlockPos chooseDigBlock(LocalPlayer player, ClientLevel level, BlockPos ore) {
		if (distanceTo(player, ore) <= REACH && lineOfSight(player, level, ore) && Safety.isBreakable(level, ore)) {
			return ore;
		}

		Vec3 from = player.getEyePosition();
		Vec3 to = Vec3.atCenterOf(ore);
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (Safety.isBreakable(level, pos) && distanceTo(player, pos) <= REACH) {
				return pos;
			}
		}

		BlockPos feet = player.blockPosition();
		BlockPos step = horizontalStep(feet, ore);
		BlockPos head = step.above();
		if (Safety.isBreakable(level, head) && distanceTo(player, head) <= REACH) {
			return head;
		}
		if (Safety.isBreakable(level, step) && distanceTo(player, step) <= REACH && !Safety.isDropAhead(level, feet, step)) {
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
			if (Safety.isBreakable(level, floor) && Safety.isSolid(level, floor.below()) && distanceTo(player, floor) <= REACH) {
				return floor;
			}
		}
		return null;
	}

	private static BlockPos horizontalStep(BlockPos from, BlockPos to) {
		int dx = Integer.compare(to.getX(), from.getX());
		int dz = Integer.compare(to.getZ(), from.getZ());
		int ax = Math.abs(to.getX() - from.getX());
		int az = Math.abs(to.getZ() - from.getZ());
		if (ax == 0 && az == 0) {
			return from;
		}
		if (ax >= az) {
			return from.offset(dx, 0, 0);
		}
		return from.offset(0, 0, dz);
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

	private static void lookAt(LocalPlayer player, BlockPos pos) {
		Vec3 eyes = player.getEyePosition();
		AABB box = new AABB(pos);
		Vec3 dest = new Vec3(
			Mth.clamp(eyes.x, box.minX + 0.08, box.maxX - 0.08),
			Mth.clamp(eyes.y, box.minY + 0.08, box.maxY - 0.08),
			Mth.clamp(eyes.z, box.minZ + 0.08, box.maxZ - 0.08)
		);
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		player.setYRot(yaw);
		player.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
		player.yRotO = player.getYRot();
		player.xRotO = player.getXRot();
	}

	/**
	 * Always try to walk toward the look target. Mine-while-walking is the
	 * normal path; sprint when the next two cells are open.
	 */
	private static boolean drive(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos aim, boolean mining) {
		BlockPos feet = player.blockPosition();
		Direction facing = player.getDirection();
		if (strafeTicks > 0) {
			strafeTicks--;
			facing = strafeSign > 0 ? facing.getClockWise() : facing.getCounterClockWise();
		}
		BlockPos ahead = feet.relative(facing);
		BlockPos ahead2 = ahead.relative(facing);

		if (Safety.cellUnsafe(level, ahead) || Safety.isDropAhead(level, feet, ahead)) {
			Direction left = player.getDirection().getClockWise();
			Direction right = player.getDirection().getCounterClockWise();
			BlockPos leftPos = feet.relative(left);
			BlockPos rightPos = feet.relative(right);
			boolean leftOk = !Safety.cellUnsafe(level, leftPos) && !Safety.isDropAhead(level, feet, leftPos);
			boolean rightOk = !Safety.cellUnsafe(level, rightPos) && !Safety.isDropAhead(level, feet, rightPos);
			if (leftOk || rightOk) {
				strafeTicks = 10;
				strafeSign = leftOk ? 1 : -1;
				ahead = leftOk ? leftPos : rightPos;
			} else {
				releaseMovement(mc);
				return mining;
			}
		}

		mc.options.keyUp.setDown(true);
		owningMove = true;

		boolean open = !Safety.isSolid(level, ahead) && !Safety.isSolid(level, ahead.above());
		boolean open2 = open && !Safety.isSolid(level, ahead2) && !Safety.isSolid(level, ahead2.above());
		boolean stepUp = Safety.isSolid(level, ahead) && !Safety.isSolid(level, ahead.above()) && !Safety.isSolid(level, ahead.above(2));
		boolean climb = aim.getY() > feet.getY() + 1 && player.onGround();
		mc.options.keyJump.setDown((stepUp || climb) && player.onGround());

		boolean sprint = open2 && player.onGround() && !stepUp;
		mc.options.keySprint.setDown(sprint);
		if (sprint) {
			player.setSprinting(true);
		}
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
		mc.options.keySprint.setDown(false);
		owningMove = false;
	}
}
