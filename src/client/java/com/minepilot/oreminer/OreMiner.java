package com.minepilot.oreminer;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.Safety;
import com.minepilot.core.SessionStats;
import com.minepilot.logic.MineMode;
import com.minepilot.logic.OreKind;
import com.minepilot.logic.PathingRules;
import com.minepilot.logic.QuotaRules;
import com.minepilot.logic.SearchStrategy;
import com.minepilot.logic.SelfCheckRules;
import com.minepilot.logic.TargetScore;
import com.minepilot.nav.PathFollower;
import com.minepilot.toolmanager.ToolManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Walks in close, mines the chosen ore, then picks up that ore's drops.
 */
public final class OreMiner {
	private static final double REACH = 4.5;
	private static final double PICKUP_RANGE = 1.25;
	private static final int STUCK_TICKS = 90;
	private static final int MAX_VISITED = 4096;
	private static final int SCAN_BUDGET = 9000;
	private static final int LOOT_TICKS = 24;

	private static BlockPos target;
	private static BlockPos digPos;
	private static BlockPos lootPos;
	private static OreKind targetType;
	private static OreKind lootType;
	private static final Set<Long> visited = new HashSet<>();
	private static final Map<Long, Integer> failedUntil = new HashMap<>();
	private static final Queue<BlockPos> vein = new ArrayDeque<>();
	private static int idleTicks;
	private static int stuckTicks;
	private static int toolTicks;
	private static int lootTicks;
	private static int tickAge;
	private static boolean owningAttack;
	private static boolean owningMove;
	private static boolean jumping;
	private static boolean collecting;
	private static BlockPos lastFeet;
	private static int noMoveTicks;
	private static SelfCheckRules.Plan plan = SelfCheckRules.Plan.KEEP;
	private static SelfCheckRules.Symptom lastSymptom = SelfCheckRules.Symptom.OK;
	private static int planAttempt;
	private static int lookBoostTicks;
	private static boolean relaxTool;
	private static boolean widenSearch;
	private static SearchStrategy overrideStrategy;
	private static int strategyShifts;
	private static int recoveries;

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
			AutomationController.notify(mc, "minepilot.notify.low_health");
			return;
		}
		if (config.pauseOnFullInventory && inventoryFull(player)) {
			release(mc);
			AutomationController.pauseFor(mc, "minepilot.notify.inventory");
			return;
		}

		tickAge++;
		if (lookBoostTicks > 0) {
			lookBoostTicks--;
		}
		failedUntil.entrySet().removeIf(e -> e.getValue() < tickAge);

		if (digPos != null && level.getBlockState(digPos).isAir()) {
			digPos = null;
			stuckTicks = 0;
		}
		if (target != null && level.getBlockState(target).isAir()) {
			SessionStats.mined(target, targetType);
			visited.add(target.asLong());
			boolean more = QuotaRules.shouldStartNewTarget(config.quotaEnabled, SessionStats.quotaMined, config.quotaAmount);
			if (more && config.mode() != MineMode.SINGLE) {
				enqueueVein(level, target, targetType, config);
			}
			startLoot(target, targetType);
			target = null;
			targetType = null;
			digPos = null;
			stuckTicks = 0;
		}

		if (collectLoot(mc, player, level)) {
			return;
		}
		if (QuotaRules.reached(config.quotaEnabled, SessionStats.quotaMined, config.quotaAmount)) {
			stop(mc, "minepilot.notify.quota", true);
			return;
		}

		if (target == null || !isStillValid(level, target, config)) {
			idleTicks++;
			if (target != null) {
				visited.add(target.asLong());
				target = null;
				digPos = null;
			}
			if (idleTicks == 1 || idleTicks % Math.max(4, config.scanIntervalTicks) == 0) {
				selectTarget(player, level, config);
			}
			if (target == null) {
				release(mc);
				if (idleTicks > config.maxSearchTicks) {
					if (config.selfCheck) {
						adopt(SelfCheckRules.Symptom.NO_TARGET, true);
						applySearchFallback(config);
						idleTicks = 0;
						if (config.stopWhenNoTargets && plan == SelfCheckRules.Plan.RESCAN && planAttempt >= 3) {
							stop(mc, "minepilot.notify.no_target", true);
							return;
						}
					} else if (config.stopWhenNoTargets) {
						stop(mc, "minepilot.notify.no_target", true);
					} else {
						idleTicks = 0;
						visited.clear();
					}
				}
				return;
			}
		}
		idleTicks = 0;

		BlockPos feetNow = player.blockPosition();
		if (lastFeet != null && lastFeet.equals(feetNow)) {
			noMoveTicks++;
		} else {
			noMoveTicks = 0;
			lastFeet = feetNow.immutable();
		}
		if (owningMove && !owningAttack && PathingRules.stuck(noMoveTicks, STUCK_TICKS)) {
			if (config.selfCheck) {
				adopt(SelfCheckRules.Symptom.NO_MOVE);
			} else {
				abandonTarget();
				release(mc);
				return;
			}
		}

		if (canMineOre(player, level, target)) {
			noteProgress();
			digPos = target;
			mine(mc, player, level, target);
			return;
		}

		if (digPos != null && Safety.allowedToMine(level, digPos, targetType) && distanceTo(player, digPos) <= REACH + 0.4) {
			mine(mc, player, level, digPos);
			return;
		}

		boolean sideFirst = config.selfCheck && plan == SelfCheckRules.Plan.SIDESTEP;
		boolean forceJump = config.selfCheck && plan == SelfCheckRules.Plan.JUMP;
		BlockPos walkAim = target;
		boolean close = distanceTo(player, target) <= REACH;
		if (!close && PathFollower.matchesGoal(target.asLong())) {
			PathFollower.advanceIfNear(player.getX(), player.getY(), player.getZ());
			BlockPos feet = player.blockPosition();
			int skips = 0;
			while (PathFollower.active() && skips < 8) {
				BlockPos wp = PathFollower.currentBlock();
				if (wp == null) {
					break;
				}
				boolean sameCol = wp.getX() == feet.getX() && wp.getZ() == feet.getZ();
				if (sameCol || canWalkInto(level, feet, wp)) {
					walkAim = wp;
					break;
				}
				PathFollower.skip();
				skips++;
			}
		}
		if (!close && walkToward(mc, player, level, walkAim, true, sideFirst, forceJump)) {
			stopAttack(mc);
			if (noMoveTicks < 8) {
				stuckTicks = 0;
				noteProgress();
			}
			return;
		}

		digPos = chooseDigBlock(player, level, target, targetType, true);
		if (digPos != null && distanceTo(player, digPos) <= REACH) {
			mine(mc, player, level, digPos);
			return;
		}

		release(mc);
		if (config.selfCheck) {
			adopt(noMoveTicks > 12 ? SelfCheckRules.Symptom.NO_MOVE : SelfCheckRules.Symptom.WALK_BLOCKED);
			if (plan == SelfCheckRules.Plan.ABANDON) {
				abandonTarget();
			} else if (plan == SelfCheckRules.Plan.JUMP && player.onGround()) {
				mc.options.keyJump.setDown(true);
				owningMove = true;
				jumping = true;
			}
		} else if (++stuckTicks > STUCK_TICKS) {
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
		failedUntil.clear();
		idleTicks = 0;
		stuckTicks = 0;
		toolTicks = 0;
		lootTicks = 0;
		tickAge = 0;
		jumping = false;
		collecting = false;
		lastFeet = null;
		noMoveTicks = 0;
		plan = SelfCheckRules.Plan.KEEP;
		lastSymptom = SelfCheckRules.Symptom.OK;
		planAttempt = 0;
		lookBoostTicks = 0;
		relaxTool = false;
		widenSearch = false;
		overrideStrategy = null;
		strategyShifts = 0;
		recoveries = 0;
		SessionStats.resetQuota();
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled && (target != null || collecting);
	}

	public static boolean isBusy() {
		return isActive() || owningAttack || owningMove;
	}

	public static String targetLabel() {
		if (collecting) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.pickup").getString();
		}
		if (target == null) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.searching").getString() + "…";
		}
		String type = targetType == null
			? net.minecraft.network.chat.Component.translatable("minepilot.status.ore").getString()
			: net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
		return type + "  " + target.getX() + " " + target.getY() + " " + target.getZ();
	}

	public static String modeLabel() {
		if (plan != SelfCheckRules.Plan.KEEP) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.recover").getString()
				+ " · "
				+ net.minecraft.network.chat.Component.translatable("minepilot.plan." + plan.name()).getString();
		}
		if (collecting) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.looting").getString();
		}
		if (target == null) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.searching").getString();
		}
		if (owningAttack) {
			return net.minecraft.network.chat.Component.translatable("minepilot.status.mining").getString();
		}
		return jumping
			? net.minecraft.network.chat.Component.translatable("minepilot.status.jumping").getString()
			: net.minecraft.network.chat.Component.translatable("minepilot.status.walking").getString();
	}

	public static String typeLabel() {
		if (targetType == null) {
			return collecting && lootType != null
				? net.minecraft.network.chat.Component.translatable(lootType.translationKey()).getString()
				: "—";
		}
		return net.minecraft.network.chat.Component.translatable(targetType.translationKey()).getString();
	}

	public static double targetDistance(LocalPlayer player) {
		if (player == null || target == null) {
			return 0.0;
		}
		return player.position().distanceTo(Vec3.atCenterOf(target));
	}

	public static BlockPos currentTarget() {
		return target;
	}

	public static boolean collecting() {
		return collecting;
	}

	public static boolean mining() {
		return owningAttack;
	}

	public static void navigateTo(Minecraft mc, BlockPos aim, boolean sprint) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || aim == null) {
			return;
		}
		if (walkToward(mc, player, mc.level, aim, true, false, false) && sprint) {
			mc.options.keySprint.setDown(true);
		}
	}

	private static boolean inventoryFull(LocalPlayer player) {
		Inventory inventory = player.getInventory();
		for (int i = 0; i < 36; i++) {
			if (inventory.getItem(i).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private static void startLoot(BlockPos pos, OreKind type) {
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
		face(player, aim, false);
		if (!walkToward(mc, player, level, walkTo, false, MinePilotConfig.INSTANCE.selfCheck, false)) {
			releaseMovement(mc);
		}
		return true;
	}

	private static ItemEntity nearestDrop(ClientLevel level, BlockPos near, OreKind type) {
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
			if (!item.isAlive() || !OreLookup.matchesDrop(type, item.getItem())) {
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
			boolean relax = MinePilotConfig.INSTANCE.selfCheck && (relaxTool || plan == SelfCheckRules.Plan.RELAX_TOOL);
			if (!ToolManager.ensureReady(mc, level.getBlockState(pos), relax)) {
				if (MinePilotConfig.INSTANCE.selfCheck) {
					adopt(SelfCheckRules.Symptom.NO_TOOL);
					if (plan == SelfCheckRules.Plan.RELAX_TOOL) {
						relaxTool = true;
					} else if (plan == SelfCheckRules.Plan.ABANDON && MinePilotConfig.INSTANCE.stopWhenNoTool) {
						stop(mc, "minepilot.notify.no_tool", true);
					}
				} else if (MinePilotConfig.INSTANCE.stopWhenNoTool) {
					stop(mc, "minepilot.notify.no_tool", true);
				}
				return;
			}
		}
		Vec3 dest = Vec3.atCenterOf(pos);
		face(player, dest, true);
		if (!aimedAt(player, level, pos)) {
			stopAttack(mc);
			releaseMovement(mc);
			lookBoostTicks = Math.max(lookBoostTicks, 12);
			face(player, dest, true);
			if (!aimedAt(player, level, pos)) {
				if (MinePilotConfig.INSTANCE.selfCheck) {
					adopt(SelfCheckRules.Symptom.AIM_MISS);
					if (plan == SelfCheckRules.Plan.ABANDON) {
						abandonTarget();
					}
				} else if (++stuckTicks > STUCK_TICKS) {
					abandonTarget();
				}
				return;
			}
		}
		mc.options.keyAttack.setDown(true);
		owningAttack = true;
		releaseMovement(mc);
		if (++stuckTicks > STUCK_TICKS) {
			if (MinePilotConfig.INSTANCE.selfCheck) {
				adopt(SelfCheckRules.Symptom.MINE_STUCK);
				if (plan == SelfCheckRules.Plan.RELAX_TOOL) {
					relaxTool = true;
					stuckTicks = 0;
				} else if (plan == SelfCheckRules.Plan.ABANDON) {
					abandonTarget();
				}
			} else {
				abandonTarget();
			}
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
			failedUntil.put(target.asLong(), tickAge + SelfCheckRules.failCooldown(planAttempt));
		}
		target = null;
		targetType = null;
		digPos = null;
		stuckTicks = 0;
		noMoveTicks = 0;
		recoveries++;
	}

	private static boolean isStillValid(ClientLevel level, BlockPos pos, MinePilotConfig config) {
		OreKind type = OreLookup.of(level.getBlockState(pos));
		return type != null && config.isOreEnabled(type);
	}

	private static void enqueueVein(ClientLevel level, BlockPos origin, OreKind mined, MinePilotConfig config) {
		if (mined == null) {
			return;
		}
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
					OreKind type = OreLookup.of(level.getBlockState(cursor));
					if (type == mined && config.isOreEnabled(type)) {
						vein.add(cursor.immutable());
					}
				}
			}
		}
	}

	private static void selectTarget(LocalPlayer player, ClientLevel level, MinePilotConfig config) {
		SearchStrategy strategy = overrideStrategy != null ? overrideStrategy : config.strategy();
		if (strategy == SearchStrategy.VEIN || config.mode() != MineMode.SINGLE) {
			while (!vein.isEmpty()) {
				BlockPos next = vein.poll();
				if (next != null && isStillValid(level, next, config) && !visited.contains(next.asLong())
					&& !failedUntil.containsKey(next.asLong())) {
					target = next;
					targetType = OreLookup.of(level.getBlockState(next));
					return;
				}
			}
		}

		BlockPos origin = player.blockPosition();
		int radius = widenSearch ? SelfCheckRules.widenRadius(config.searchRadius, 32) : config.searchRadius;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int minY = level.getMinY() + 1;
		int maxY = level.getMaxY() - 1;
		int checks = 0;
		BlockPos bestPos = null;
		OreKind bestKind = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		OreKind lastKind = lootType;

		for (int r = 1; r <= radius && checks < SCAN_BUDGET; r++) {
			for (int dx = -r; dx <= r && checks < SCAN_BUDGET; dx++) {
				for (int dz = -r; dz <= r && checks < SCAN_BUDGET; dz++) {
					for (int dy = -r; dy <= r; dy++) {
						if (Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz)) != r) {
							continue;
						}
						checks++;
						int y = origin.getY() + dy;
						if (y < minY || y > maxY) {
							continue;
						}
						cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
						long key = cursor.asLong();
						if (visited.contains(key) || failedUntil.containsKey(key)) {
							continue;
						}
						BlockState state = level.getBlockState(cursor);
						if (state.isAir()) {
							continue;
						}
						OreKind type = OreLookup.of(state);
						if (type == null || !config.isOreEnabled(type)) {
							continue;
						}
						double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
						double score = TargetScore.score(strategy, config.getPriority(type), dist, dy);
						if (strategy == SearchStrategy.VEIN && lastKind != null && type == lastKind) {
							score += 80.0;
						}
						if (TargetScore.better(score, bestScore)) {
							bestScore = score;
							bestPos = cursor.immutable();
							bestKind = type;
						}
					}
				}
			}
		}

		if (visited.size() > MAX_VISITED) {
			visited.clear();
		}
		target = bestPos;
		targetType = bestKind;
	}

	private static boolean canMineOre(LocalPlayer player, ClientLevel level, BlockPos pos) {
		return Safety.isBreakable(level, pos)
			&& distanceTo(player, pos) <= REACH
			&& lineOfSight(player, level, pos);
	}

	private static BlockPos chooseDigBlock(LocalPlayer player, ClientLevel level, BlockPos ore, OreKind type, boolean aggressive) {
		HitResult hit = level.clip(new ClipContext(
			player.getEyePosition(),
			Vec3.atCenterOf(ore),
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (!pos.equals(ore) && canTunnel(player, level, pos, type)) {
				return pos;
			}
		}

		BlockPos step = nextCell(player.blockPosition(), ore);
		if (step == null) {
			return null;
		}
		BlockPos head = step.above();
		if (canTunnel(player, level, head, type)) {
			return head;
		}
		if (canTunnel(player, level, step, type) && !Safety.isDropAhead(level, player.blockPosition(), step)) {
			return step;
		}
		if (aggressive) {
			BlockPos feet = player.blockPosition();
			int dx = Integer.compare(ore.getX(), feet.getX());
			int dz = Integer.compare(ore.getZ(), feet.getZ());
			BlockPos[] extra = {
				feet.offset(dx, 1, 0),
				feet.offset(0, 1, dz),
				feet.offset(dx, 0, dz),
				feet.above().offset(dx, 0, 0),
				feet.above().offset(0, 0, dz),
				feet.offset(dx, 1, dz)
			};
			for (BlockPos pos : extra) {
				if (canTunnel(player, level, pos, type)) {
					return pos;
				}
			}
		}
		return null;
	}

	private static boolean canTunnel(LocalPlayer player, ClientLevel level, BlockPos pos, OreKind type) {
		return Safety.allowedToMine(level, pos, type)
			&& distanceTo(player, pos) <= REACH
			&& !PathingRules.avoidBreakFiller(pos.equals(target), Safety.hasAdjacentLava(level, pos));
	}

	private static boolean walkToward(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos aim, boolean lookAtAim, boolean sideFirst, boolean forceJump) {
		BlockPos feet = player.blockPosition();
		if (aim.getX() == feet.getX() && aim.getZ() == feet.getZ()) {
			if ((aim.getY() > feet.getY() || forceJump) && player.onGround() && !Safety.isSolid(level, feet.above(2))) {
				if (lookAtAim) {
					lookWalk(player, aim, aim);
				}
				mc.options.keyUp.setDown(false);
				mc.options.keyJump.setDown(true);
				mc.options.keySprint.setDown(PathFollower.wantSprint() && MinePilotConfig.INSTANCE.pathSprint);
				owningMove = true;
				jumping = true;
				return true;
			}
			releaseMovement(mc);
			return false;
		}

		BlockPos step = pickWalkCell(level, feet, aim, sideFirst);
		if (step == null || !canWalkInto(level, feet, step)) {
			releaseMovement(mc);
			return false;
		}

		boolean rise = Safety.isSolid(level, step) && !Safety.isSolid(level, step.above());
		boolean needJump = player.onGround() && (rise || forceJump);

		if (lookAtAim) {
			lookWalk(player, step, aim);
		}
		mc.options.keyUp.setDown(true);
		mc.options.keyJump.setDown(needJump);
		mc.options.keySprint.setDown(PathFollower.wantSprint() && MinePilotConfig.INSTANCE.pathSprint);
		owningMove = true;
		jumping = needJump;
		return true;
	}

	private static BlockPos pickWalkCell(ClientLevel level, BlockPos feet, BlockPos aim, boolean preferSide) {
		int dx = Integer.compare(aim.getX(), feet.getX());
		int dz = Integer.compare(aim.getZ(), feet.getZ());
		BlockPos alongX = dx == 0 ? null : feet.offset(dx, 0, 0);
		BlockPos alongZ = dz == 0 ? null : feet.offset(0, 0, dz);
		BlockPos diag = dx != 0 && dz != 0 ? feet.offset(dx, 0, dz) : null;
		BlockPos left = feet.offset(-dz, 0, dx);
		BlockPos right = feet.offset(dz, 0, -dx);
		boolean preferX = Math.abs(aim.getX() - feet.getX()) >= Math.abs(aim.getZ() - feet.getZ());
		BlockPos[] order = preferSide
			? new BlockPos[] {left, right, alongX, alongZ, diag}
			: (preferX
				? new BlockPos[] {alongX, alongZ, diag, left, right}
				: new BlockPos[] {alongZ, alongX, diag, left, right});
		for (BlockPos candidate : order) {
			if (candidate != null && canWalkInto(level, feet, candidate)) {
				return candidate;
			}
		}
		return preferX ? alongX : alongZ;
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
		boolean cellUnsafe = Safety.cellUnsafe(level, step);
		boolean solidStep = Safety.isSolid(level, step);
		boolean solidHead = Safety.isSolid(level, step.above());
		boolean solidCeiling = Safety.isSolid(level, step.above(2));
		boolean dropVoid = Safety.isDropAhead(level, feet, step);
		BlockState floor = level.getBlockState(step.below());
		boolean floorHazard = Safety.isHazard(floor, level.getFluidState(step.below()));
		boolean belowWorld = step.getY() <= level.getMinY();
		boolean riseUnsafe = solidStep && Safety.cellUnsafe(level, step.above());
		return PathingRules.canStep(cellUnsafe, solidStep, solidHead, solidCeiling, dropVoid, floorHazard, belowWorld, riseUnsafe);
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
		face(player, new Vec3(dest.x, mixedY, dest.z), false);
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

	private static void face(LocalPlayer player, Vec3 dest, boolean snap) {
		Vec3 eyes = player.getEyePosition();
		double dx = dest.x - eyes.x;
		double dy = dest.y - eyes.y;
		double dz = dest.z - eyes.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
		if (snap) {
			player.setYRot(yaw);
			player.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
			return;
		}
		float dyaw = Mth.wrapDegrees(yaw - player.getYRot());
		float dpitch = Mth.wrapDegrees(pitch - player.getXRot());
		float cap = SelfCheckRules.lookCap(lookBoostTicks > 0);
		float gain = lookBoostTicks > 0 ? 0.55F : 0.32F;
		float stepYaw = Mth.clamp(dyaw * gain, -cap, cap);
		float stepPitch = Mth.clamp(dpitch * gain, -cap, cap);
		if (Math.abs(dyaw) < 0.35F) {
			stepYaw = dyaw;
		}
		if (Math.abs(dpitch) < 0.35F) {
			stepPitch = dpitch;
		}
		player.setYRot(player.getYRot() + stepYaw);
		player.setXRot(Mth.clamp(player.getXRot() + stepPitch, -90.0F, 90.0F));
	}

	private static void adopt(SelfCheckRules.Symptom symptom) {
		adopt(symptom, tickAge % 15 == 0);
	}

	private static void adopt(SelfCheckRules.Symptom symptom, boolean bump) {
		if (symptom == SelfCheckRules.Symptom.OK) {
			noteProgress();
			return;
		}
		if (symptom != lastSymptom) {
			lastSymptom = symptom;
			planAttempt = 0;
		} else if (bump) {
			planAttempt++;
		}
		SelfCheckRules.Plan next = SelfCheckRules.next(symptom, planAttempt);
		if (next != plan) {
			recoveries++;
		}
		plan = next;
		if (plan == SelfCheckRules.Plan.REAIM) {
			lookBoostTicks = Math.max(lookBoostTicks, 20);
		}
		if (plan == SelfCheckRules.Plan.RELAX_TOOL) {
			relaxTool = true;
		}
		if (plan == SelfCheckRules.Plan.WIDEN) {
			widenSearch = true;
		}
	}

	private static void noteProgress() {
		plan = SelfCheckRules.Plan.KEEP;
		lastSymptom = SelfCheckRules.Symptom.OK;
		planAttempt = 0;
	}

	private static void applySearchFallback(MinePilotConfig config) {
		switch (plan) {
			case WIDEN -> {
				widenSearch = true;
				recoveries++;
			}
			case NEXT_STRATEGY -> {
				SearchStrategy current = overrideStrategy != null ? overrideStrategy : config.strategy();
				overrideStrategy = SelfCheckRules.nextStrategy(current);
				strategyShifts++;
				recoveries++;
			}
			case RESCAN -> {
				visited.clear();
				widenSearch = true;
				overrideStrategy = SelfCheckRules.nextStrategy(
					overrideStrategy != null ? overrideStrategy : config.strategy()
				);
				strategyShifts = 0;
				recoveries++;
			}
			default -> visited.clear();
		}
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
