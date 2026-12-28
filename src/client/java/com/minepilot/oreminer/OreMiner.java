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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Walks in close, mines, then picks up drops. Camera eases instead of snapping.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final double ORE_MINE_RANGE = 2.8;
	private static final double PICKUP_RANGE = 1.25;
	private static final int STUCK_TICKS = 90;
	private static final int IDLE_SCAN_TICKS = 12;
	private static final int LOOT_TICKS = 28;
	private static final int MAX_VISITED = 4096;
	private static final float LOOK_MAX = 7.0F;

	private static BlockPos target;
	private static BlockPos digPos;
	private static BlockPos lootPos;
	private static OreType targetType;
	private static OreType lootType;
	private static final Set<Long> visited = new HashSet<>();
	private static final Queue<BlockPos> vein = new ArrayDeque<>();
	private static int idleTicks;
	private static int stuckTicks;
	private static int toolTicks;
	private static int lootTicks;
	private static boolean owningAttack;
	private static boolean owningMove;
	private static boolean jumping;
	private static boolean collecting;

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
			enqueueVein(level, target, targetType, config);
			startLoot(target, targetType);
			target = null;
			targetType = null;
			digPos = null;
			stuckTicks = 0;
		}

		if (collectLoot(mc, player, level)) {
			return;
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

		if (canMineOre(player, level, target)) {
			digPos = target;
			mine(mc, player, level, target);
			return;
		}

		if (digPos != null && allowedToMine(level, digPos, targetType) && distanceTo(player, digPos) <= REACH + 0.4) {
			mine(mc, player, level, digPos);
			return;
		}

		if (walkToward(mc, player, level, target, true)) {
			stopAttack(mc);
			stuckTicks = 0;
			return;
		}

		digPos = chooseDigBlock(player, level, target, targetType);
		if (digPos != null && distanceTo(player, digPos) <= REACH) {
			mine(mc, player, level, digPos);
			return;
		}

		release(mc);
		if (++stuckTicks > STUCK_TICKS) {
			abandonTarget();
		}
	}

	public static void release(Minecraft mc) {
		stopAttack(mc);
		releaseMovement(mc);
		collecting = false;
	}

	public static void reset() {
		target = null;
		targetType = null;
		digPos = null;
		lootPos = null;
		lootType = null;
		vein.clear();
		visited.clear();
		idleTicks = 0;
		stuckTicks = 0;
		toolTicks = 0;
		lootTicks = 0;
		jumping = false;
		collecting = false;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && (target != null || collecting);
	}

	public static String targetLabel() {
		if (collecting) {
			return "Picking up drops";
		}
		if (target == null) {
			return "Searching…";
		}
		String type = targetType == null ? "Ore" : net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static String modeLabel() {
		if (collecting) {
			return "Looting";
		}
		if (target == null) {
			return "Searching";
		}
		if (owningAttack) {
			return "Mining";
		}
		return jumping ? "Jumping" : "Walking";
	}

	public static BlockPos currentTarget() {
		return target;
	}

	private static void startLoot(BlockPos pos, OreType type) {
		lootPos = pos.immutable();
		lootType = type;
		lootTicks = LOOT_TICKS;
		collecting = true;
	}

	private static boolean collectLoot(Minecraft mc, LocalPlayer player, ClientLevel level) {
		if (lootTicks <= 0 && lootPos == null) {
			collecting = false;
			lootType = null;
			return false;
		}
		collecting = true;
		stopAttack(mc);

		ItemEntity drop = nearestDrop(level, lootPos, lootType);
		Vec3 aim;
		if (drop != null) {
			aim = drop.position();
		} else if (lootPos != null) {
			aim = Vec3.atCenterOf(lootPos);
		} else {
			lootTicks = 0;
			lootType = null;
			collecting = false;
			return false;
		}

		double dist = player.position().distanceTo(new Vec3(aim.x, player.getY(), aim.z));
		if (dist <= PICKUP_RANGE || --lootTicks <= 0) {
			lootPos = null;
			lootType = null;
			lootTicks = 0;
			collecting = false;
			releaseMovement(mc);
			return false;
		}

		BlockPos walkTo = BlockPos.containing(aim.x, player.getY(), aim.z);
		smoothLook(player, aim);
		if (!walkToward(mc, player, level, walkTo, false)) {
			releaseMovement(mc);
		}
		return true;
	}

	private static ItemEntity nearestDrop(ClientLevel level, BlockPos near, OreType type) {
		if (near == null || type == null) {
			return null;
		}
		AABB box = new AABB(
			near.getX() - 2.5, near.getY() - 2.0, near.getZ() - 2.5,
			near.getX() + 3.5, near.getY() + 3.0, near.getZ() + 3.5
		);
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box);
		ItemEntity best = null;
		double bestD = Double.MAX_VALUE;
		Vec3 origin = Vec3.atCenterOf(near);
		for (ItemEntity item : items) {
			if (!item.isAlive() || !type.matchesDrop(item.getItem())) {
				continue;
			}
			double d = item.position().distanceToSqr(origin);
			if (d < bestD) {
				bestD = d;
				best = item;
			}
		}
		return best;
	}

	private static void mine(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos pos) {
		if (toolTicks == 0 || ++toolTicks >= 15) {
			toolTicks = 1;
			if (!ToolManager.ensureReady(mc, level.getBlockState(pos))) {
				stop(mc, "minepilot.notify.no_tool", true);
				return;
			}
		}
		Vec3 dest = Vec3.atCenterOf(pos);
		smoothLook(player, dest);
		if (!aimedAt(player, level, pos)) {
			stopAttack(mc);
			releaseMovement(mc);
			return;
		}
		mc.options.keyAttack.setDown(true);
		owningAttack = true;
		releaseMovement(mc);
		if (++stuckTicks > STUCK_TICKS) {
			abandonTarget();
		}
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

	private static void enqueueVein(ClientLevel level, BlockPos origin, OreType mined, MinePilotConfig config) {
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
					if (type != null && type == mined && config.isOreEnabled(type)) {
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

	private static boolean canMineOre(LocalPlayer player, ClientLevel level, BlockPos pos) {
		return Safety.isBreakable(level, pos)
			&& distanceTo(player, pos) <= ORE_MINE_RANGE
			&& lineOfSight(player, level, pos);
	}

	private static BlockPos chooseDigBlock(LocalPlayer player, ClientLevel level, BlockPos ore, OreType type) {
		HitResult hit = level.clip(new ClipContext(
			player.getEyePosition(),
			Vec3.atCenterOf(ore),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (!pos.equals(ore) && allowedToMine(level, pos, type) && distanceTo(player, pos) <= REACH) {
				return pos;
			}
		}

		BlockPos step = nextCell(player.blockPosition(), ore);
		if (step == null) {
			return null;
		}
		BlockPos head = step.above();
		if (allowedToMine(level, head, type) && distanceTo(player, head) <= REACH) {
			return head;
		}
		if (allowedToMine(level, step, type) && distanceTo(player, step) <= REACH && !Safety.isDropAhead(level, player.blockPosition(), step)) {
			return step;
		}
		return null;
	}

	/** Only the chosen ore, or ordinary stone/dirt in the way — never chests, other ores, or valuables. */
	private static boolean allowedToMine(ClientLevel level, BlockPos pos, OreType wanted) {
		BlockState state = level.getBlockState(pos);
		if (!Safety.isBreakable(level, pos)) {
			return false;
		}
		OreType ore = OreType.of(state);
		if (ore != null) {
			return ore == wanted;
		}
		return isFiller(state);
	}

	private static boolean isFiller(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (id == null) {
			return false;
		}
		String path = id.getPath();
		if (path.contains("chest") || path.contains("barrel") || path.contains("shulker")
			|| path.contains("spawner") || path.contains("vault") || path.contains("furnace")
			|| path.contains("table") || path.contains("hopper") || path.contains("anvil")
			|| path.contains("beacon") || path.contains("bed") || path.contains("door")
			|| path.contains("portal") || path.contains("obsidian") || path.contains("amethyst")
			|| path.contains("budding") || path.contains("spawner") || path.contains("command")
			|| path.contains("gilded") || path.contains("ancient") || path.contains("debris")) {
			return false;
		}
		return path.equals("stone") || path.equals("cobblestone") || path.equals("dirt")
			|| path.equals("grass_block") || path.equals("gravel") || path.equals("sand")
			|| path.equals("red_sand") || path.equals("granite") || path.equals("diorite")
			|| path.equals("andesite") || path.equals("tuff") || path.equals("calcite")
			|| path.equals("netherrack") || path.equals("end_stone") || path.equals("clay")
			|| path.equals("soul_sand") || path.equals("soul_soil") || path.equals("smooth_basalt")
			|| path.equals("dripstone_block") || path.equals("cobbled_deepslate")
			|| (path.contains("deepslate") && !path.contains("ore") && !path.contains("chest"))
			|| path.contains("basalt") || path.equals("blackstone")
			|| path.contains("nylium") || path.contains("sandstone")
			|| path.contains("terracotta") || path.contains("cobble");
	}

	private static boolean walkToward(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos aim, boolean lookAtAim) {
		BlockPos feet = player.blockPosition();
		if (aim.getX() == feet.getX() && aim.getZ() == feet.getZ()) {
			if (aim.getY() > feet.getY() && player.onGround() && !Safety.isSolid(level, feet.above(2))) {
				if (lookAtAim) {
					lookWalk(player, aim, aim);
				}
				mc.options.keyUp.setDown(false);
				mc.options.keyJump.setDown(true);
				mc.options.keySprint.setDown(false);
				owningMove = true;
				jumping = true;
				return true;
			}
			releaseMovement(mc);
			return false;
		}

		BlockPos step = pickWalkCell(level, feet, aim);
		if (step == null || !canWalkInto(level, feet, step)) {
			releaseMovement(mc);
			return false;
		}

		boolean rise = Safety.isSolid(level, step) && !Safety.isSolid(level, step.above());
		boolean needJump = player.onGround() && rise;

		if (lookAtAim) {
			lookWalk(player, step, aim);
		}
		mc.options.keyUp.setDown(true);
		mc.options.keyJump.setDown(needJump);
		mc.options.keySprint.setDown(false);
		owningMove = true;
		jumping = needJump;
		return true;
	}

	private static BlockPos pickWalkCell(ClientLevel level, BlockPos feet, BlockPos aim) {
		int dx = Integer.compare(aim.getX(), feet.getX());
		int dz = Integer.compare(aim.getZ(), feet.getZ());
		BlockPos alongX = dx == 0 ? null : feet.offset(dx, 0, 0);
		BlockPos alongZ = dz == 0 ? null : feet.offset(0, 0, dz);
		boolean preferX = Math.abs(aim.getX() - feet.getX()) >= Math.abs(aim.getZ() - feet.getZ());
		BlockPos first = preferX ? alongX : alongZ;
		BlockPos second = preferX ? alongZ : alongX;
		if (first != null && canWalkInto(level, feet, first)) {
			return first;
		}
		if (second != null && canWalkInto(level, feet, second)) {
			return second;
		}
		return first != null ? first : second;
	}

	private static BlockPos nextCell(BlockPos feet, BlockPos aim) {
		int dx = Integer.compare(aim.getX(), feet.getX());
		int dz = Integer.compare(aim.getZ(), feet.getZ());
		if (dx == 0 && dz == 0) {
			return feet;
		}
		if (Math.abs(aim.getX() - feet.getX()) >= Math.abs(aim.getZ() - feet.getZ())) {
			return feet.offset(dx, 0, 0);
		}
		return feet.offset(0, 0, dz);
	}

	static boolean canWalkInto(ClientLevel level, BlockPos feet, BlockPos step) {
		if (Safety.cellUnsafe(level, step)) {
			return false;
		}
		boolean rise = Safety.isSolid(level, step);
		boolean head = Safety.isSolid(level, step.above());
		if (rise && head) {
			return false;
		}
		if (rise) {
			return !Safety.isSolid(level, step.above(2)) && !Safety.cellUnsafe(level, step.above());
		}
		if (Safety.isDropAhead(level, feet, step)) {
			return false;
		}
		BlockState floor = level.getBlockState(step.below());
		return !Safety.isHazard(floor, level.getFluidState(step.below()));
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

	private static void lookWalk(LocalPlayer player, BlockPos step, BlockPos aim) {
		Vec3 eyes = player.getEyePosition();
		Vec3 dest = new Vec3(step.getX() + 0.5, eyes.y, step.getZ() + 0.5);
		double oreY = aim.getY() + 0.5;
		double mixedY = eyes.y + (oreY - eyes.y) * 0.2;
		smoothLook(player, new Vec3(dest.x, mixedY, dest.z));
	}

	private static boolean aimedAt(LocalPlayer player, ClientLevel level, BlockPos pos) {
		HitResult hit = level.clip(new ClipContext(
			player.getEyePosition(),
			player.getEyePosition().add(player.getLookAngle().scale(REACH + 0.25)),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		return hit instanceof BlockHitResult block
			&& hit.getType() == HitResult.Type.BLOCK
			&& block.getBlockPos().equals(pos);
	}

	private static void smoothLook(LocalPlayer player, Vec3 dest) {
		Vec3 eyes = player.getEyePosition();
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		float dyaw = Mth.wrapDegrees(yaw - player.getYRot());
		float dpitch = Mth.wrapDegrees(pitch - player.getXRot());
		float stepYaw = Mth.clamp(dyaw * 0.32F, -LOOK_MAX, LOOK_MAX);
		float stepPitch = Mth.clamp(dpitch * 0.32F, -LOOK_MAX, LOOK_MAX);
		if (Math.abs(dyaw) < 0.35F) {
			stepYaw = dyaw;
		}
		if (Math.abs(dpitch) < 0.35F) {
			stepPitch = dpitch;
		}
		player.setYRot(player.getYRot() + stepYaw);
		player.setXRot(Mth.clamp(player.getXRot() + stepPitch, -90.0F, 90.0F));
	}

	private static void stopAttack(Minecraft mc) {
		if (!owningAttack) {
			return;
		}
		mc.options.keyAttack.setDown(false);
		owningAttack = false;
	}

	private static void releaseMovement(Minecraft mc) {
		jumping = false;
		if (!owningMove) {
			return;
		}
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
		mc.options.keySprint.setDown(false);
		owningMove = false;
	}
}
