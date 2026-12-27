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

import java.util.HashSet;
import java.util.Set;

/**
 * Scans a bounded radius, picks a reachable ore, looks at it, walks on
 * existing ground, and mines through the vanilla attack key.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final int STUCK_TICKS = 50;
	private static final int SCAN_INTERVAL = 8;
	private static final int MAX_VISITED = 2048;

	private static BlockPos target;
	private static OreType targetType;
	private static final Set<Long> visited = new HashSet<>();
	private static int scanCooldown;
	private static int stuckTicks;
	private static double lastDistance = Double.MAX_VALUE;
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
			clearTarget();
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

		BlockState state = level.getBlockState(target);
		if (!ToolManager.ensureReady(mc, state)) {
			stop(mc, "minepilot.notify.no_tool", true);
			return;
		}

		double distance = distanceTo(player, target);
		lookAt(player, target);

		if (distance <= REACH && lineOfSight(player, level, target)) {
			releaseMovement(mc);
			mc.options.keyAttack.setDown(true);
			owningAttack = true;
			if (distance >= lastDistance - 0.01) {
				stuckTicks++;
			} else {
				stuckTicks = 0;
			}
		} else {
			if (owningAttack) {
				mc.options.keyAttack.setDown(false);
				owningAttack = false;
			}
			if (!walkTowards(mc, player, level, target)) {
				abandonTarget();
			}
		}

		if (stuckTicks > STUCK_TICKS) {
			abandonTarget();
		}
		lastDistance = distance;
	}

	public static void release(Minecraft mc) {
		if (owningAttack) {
			mc.options.keyAttack.setDown(false);
			owningAttack = false;
		}
		releaseMovement(mc);
	}

	public static void reset() {
		clearTarget();
		visited.clear();
		scanCooldown = 0;
		idleTicks = 0;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && target != null;
	}

	public static String targetLabel() {
		if (target == null) {
			return "None";
		}
		String type = targetType == null ? "Ore" : net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static BlockPos currentTarget() {
		return target;
	}

	private static void stop(Minecraft mc, String key, boolean disable) {
		release(mc);
		clearTarget();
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
		clearTarget();
	}

	private static void clearTarget() {
		target = null;
		targetType = null;
		stuckTicks = 0;
		lastDistance = Double.MAX_VALUE;
	}

	private static boolean isStillValid(ClientLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		OreType type = OreType.of(state);
		return type != null && MinePilotConfig.INSTANCE.isOreEnabled(type);
	}

	private static void selectTarget(LocalPlayer player, ClientLevel level, MinePilotConfig config) {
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
					long packed = cursor.asLong();
					if (visited.contains(packed)) {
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
					if (!isExposed(level, cursor) && !withinReach(player, cursor)) {
						continue;
					}
					if (Safety.areaUnsafe(level, cursor, 1)) {
						continue;
					}
					double distSq = player.position().distanceToSqr(Vec3.atCenterOf(cursor));
					// Prefer closer, slightly prefer same Y to avoid cliff walks.
					double score = distSq + Math.abs(dy) * 1.4;
					if (!isExposed(level, cursor)) {
						score += 40.0;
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
			BlockPos neighbor = pos.relative(direction);
			if (level.getBlockState(neighbor).isAir() || !level.getFluidState(neighbor).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static boolean withinReach(LocalPlayer player, BlockPos pos) {
		return distanceTo(player, pos) <= REACH;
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
		Vec3 dest = Vec3.atCenterOf(pos);
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		player.setYRot(smoothAngle(player.getYRot(), yaw, 18.0F));
		player.setXRot(Mth.clamp(smoothAngle(player.getXRot(), pitch, 14.0F), -90.0F, 90.0F));
		player.yRotO = player.getYRot();
		player.xRotO = player.getXRot();
	}

	private static float smoothAngle(float from, float to, float maxStep) {
		return from + Mth.clamp(Mth.wrapDegrees(to - from), -maxStep, maxStep);
	}

	private static boolean walkTowards(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos pos) {
		BlockPos feet = player.blockPosition();
		Direction facing = player.getDirection();
		BlockPos ahead = feet.relative(facing);
		if (Safety.isDropAhead(level, feet, ahead) || Safety.areaUnsafe(level, ahead, 1)) {
			return false;
		}
		mc.options.keyUp.setDown(true);
		owningMove = true;
		boolean step = Safety.isSolid(level, ahead) && !Safety.isSolid(level, ahead.above()) && !Safety.isSolid(level, ahead.above(2));
		mc.options.keyJump.setDown(step && player.onGround());
		if (distanceTo(player, pos) >= lastDistance - 0.02) {
			stuckTicks++;
		} else {
			stuckTicks = 0;
		}
		return true;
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
