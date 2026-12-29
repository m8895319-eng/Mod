package com.minepilot.engine;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.logic.EngineRules;
import com.minepilot.logic.EngineState;
import com.minepilot.logic.WatchdogRules;
import com.minepilot.logic.path.PathFinder;
import com.minepilot.logic.path.PathLimits;
import com.minepilot.logic.path.PathPos;
import com.minepilot.logic.path.PathResult;
import com.minepilot.nav.PathFollower;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.path.PathPlanner;
import com.minepilot.path.WorldScanner;
import com.minepilot.safety.SafetyEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Autonomous job + state machine. Pathfinding is off-thread; actuation stays on tick.
 */
public final class MineEngine {
	public enum Job {
		NONE,
		MINE,
		GOTO
	}

	private static EngineState state = EngineState.IDLE;
	private static EngineState resumeAt = EngineState.IDLE;
	private static Job job = Job.NONE;
	private static String command = "";
	private static String lastError = "";
	private static BlockPos gotoTarget;
	private static BlockPos plannedFor;
	private static int replanCount;
	private static int planTicks;
	private static int noProgress;
	private static int identicalPlans;
	private static long lastPathSig;
	private static BlockPos lastFeet;
	private static BlockPos skipPathFor;
	private static final ArrayDeque<BlockPos> tour = new ArrayDeque<>();
	private static int headingTicks;
	private static String gotoLabel = "";

	private MineEngine() {
	}

	public static void tick(Minecraft mc, boolean minerOn) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			reset();
			return;
		}

		String hazard = SafetyEngine.inspect(mc);
		if (hazard != null && state != EngineState.PAUSED && state != EngineState.ERROR) {
			SafetyEngine.remember(hazard);
			if ("death".equals(hazard) || "lava".equals(hazard)) {
				lastError = hazard;
				PathFollower.clear();
				PathPlanner.cancel();
				OreMiner.release(mc);
				setState(EngineState.ERROR);
				return;
			}
		}

		if (job == Job.NONE && minerOn) {
			beginMine();
		}
		if (job == Job.MINE && !minerOn && state != EngineState.PAUSED) {
			idle();
		}

		switch (state) {
			case PAUSED, ERROR, COMPLETED, IDLE -> {
				return;
			}
			default -> {
			}
		}

		if (job == Job.GOTO) {
			tickGoto(mc, player);
			return;
		}
		if (job == Job.MINE && minerOn) {
			tickMine(mc, player);
		}
	}

	private static void tickMine(Minecraft mc, LocalPlayer player) {
		BlockPos target = OreMiner.currentTarget();
		if (OreMiner.collecting()) {
			setState(EngineState.COLLECTING);
		} else if (OreMiner.isBusy() && target == null && !PathFollower.active()) {
			setState(EngineState.SEARCHING);
		}
		if (target == null) {
			if (state != EngineState.SEARCHING && state != EngineState.COLLECTING) {
				setState(EngineState.SEARCHING);
			}
			PathFollower.clear();
			plannedFor = null;
			skipPathFor = null;
			return;
		}
		if (OreMiner.collecting()) {
			setState(EngineState.COLLECTING);
		} else if (OreMiner.isBusy()) {
			setState(EngineState.MINING);
		}
	}

	private static void tickGoto(Minecraft mc, LocalPlayer player) {
		if (gotoTarget == null) {
			idle();
			return;
		}
		maybePlan(mc, player, gotoTarget);
		PathResult ready = PathPlanner.takeReady();
		if (ready != null) {
			handlePlan(ready, gotoTarget);
		}
		if (PathPlanner.busy()) {
			planTicks++;
			if (WatchdogRules.planningTooLong(planTicks, WatchdogRules.defaultPlanTicks())) {
				fail("timeout");
			} else {
				setState(EngineState.PLANNING);
			}
			return;
		}
		if (near(player, gotoTarget, 1.6)) {
			PathFollower.clear();
			OreMiner.release(mc);
			if (advanceTour(mc)) {
				return;
			}
			command = "";
			setState(EngineState.COMPLETED);
			job = Job.NONE;
			return;
		}
		if (PathFollower.finished()) {
			PathFollower.clear();
			plannedFor = null;
			skipPathFor = gotoTarget.immutable();
			headingTicks = 0;
		}
		if (PathFollower.active()) {
			setState(EngineState.NAVIGATING);
			PathFollower.advanceIfNear(player.getX(), player.getY(), player.getZ());
			BlockPos step = PathFollower.currentBlock();
			if (step != null) {
				OreMiner.navigateTo(mc, step, PathFollower.wantSprint() && MinePilotConfig.INSTANCE.pathSprint);
			}
		} else if (skipPathFor != null && skipPathFor.equals(gotoTarget)) {
			headingTicks++;
			OreMiner.navigateTo(mc, gotoTarget, MinePilotConfig.INSTANCE.pathSprint);
			setState(EngineState.NAVIGATING);
			if (headingTicks >= 40) {
				skipPathFor = null;
				plannedFor = null;
				headingTicks = 0;
			}
		} else {
			replan(mc, player, gotoTarget);
		}
		watchProgress(player, gotoTarget);
	}

	private static void maybePlan(Minecraft mc, LocalPlayer player, BlockPos target) {
		if (target == null) {
			return;
		}
		if (skipPathFor != null && skipPathFor.equals(target)) {
			return;
		}
		if (plannedFor != null && plannedFor.equals(target)) {
			return;
		}
		if (PathPlanner.busy()) {
			return;
		}
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		int r = Math.min(12, Math.max(8, c.searchRadius));
		var grid = WorldScanner.capture(mc.level, player.blockPosition(), r, 6, 6);
		PathPos start = new PathPos(player.blockPosition().getX(), player.blockPosition().getY(), player.blockPosition().getZ());
		PathPos raw = new PathPos(target.getX(), target.getY(), target.getZ());
		PathPos goal = PathFinder.clampGoal(grid, raw);
		PathPlanner.request(grid, start, goal, new PathLimits(c.pathMaxNodes, c.pathMaxMs, 256));
		plannedFor = target.immutable();
		planTicks = 0;
		setState(EngineState.PLANNING);
	}

	private static void handlePlan(PathResult result, BlockPos target) {
		planTicks = 0;
		if (result.ok) {
			long sig = result.length() * 31L + (result.end() == null ? 0 : result.end().pack());
			if (sig == lastPathSig) {
				identicalPlans++;
			} else {
				identicalPlans = 0;
				lastPathSig = sig;
			}
			PathFollower.set(result, target.asLong());
			replanCount = 0;
			setState(EngineState.NAVIGATING);
		} else if (job == Job.MINE) {
			PathFollower.clear();
			skipPathFor = target.immutable();
			setState(EngineState.MINING);
		} else {
			PathFollower.clear();
			skipPathFor = target.immutable();
			headingTicks = 0;
			setState(EngineState.NAVIGATING);
		}
	}

	private static void replan(Minecraft mc, LocalPlayer player, BlockPos target) {
		replanCount++;
		plannedFor = null;
		PathFollower.clear();
		if (WatchdogRules.replanStorm(replanCount, WatchdogRules.defaultReplanLimit())
			|| WatchdogRules.loopedPath(identicalPlans, 3)) {
			fail("replan");
			return;
		}
		setState(EngineState.REPLANNING);
		maybePlan(mc, player, target);
	}

	private static void watchProgress(LocalPlayer player, BlockPos target) {
		BlockPos feet = player.blockPosition();
		if (lastFeet != null && lastFeet.equals(feet)) {
			noProgress++;
		} else {
			noProgress = 0;
			lastFeet = feet.immutable();
		}
		if (WatchdogRules.stalled(noProgress, WatchdogRules.defaultStallTicks())) {
			noProgress = 0;
			plannedFor = null;
			skipPathFor = null;
			PathFollower.clear();
			PathPlanner.cancel();
			if (job == Job.GOTO) {
				setState(EngineState.REPLANNING);
				return;
			}
			replanCount++;
			if (WatchdogRules.replanStorm(replanCount, WatchdogRules.defaultReplanLimit())) {
				fail("stuck");
			} else {
				setState(EngineState.REPLANNING);
			}
		}
	}

	public static void beginMine() {
		job = Job.MINE;
		command = "mine";
		lastError = "";
		replanCount = 0;
		skipPathFor = null;
		plannedFor = null;
		PathFollower.clear();
		PathPlanner.cancel();
		setState(EngineState.SEARCHING);
	}

	public static void beginGoto(int x, int y, int z) {
		beginGoto(x, y, z, "goto " + x + " " + y + " " + z, true);
	}

	public static void beginGoto(int x, int y, int z, String label, boolean clearTour) {
		job = Job.GOTO;
		gotoTarget = new BlockPos(x, y, z);
		gotoLabel = label == null || label.isEmpty() ? ("goto " + x + " " + y + " " + z) : label;
		command = gotoLabel;
		plannedFor = null;
		skipPathFor = null;
		headingTicks = 0;
		replanCount = 0;
		lastError = "";
		if (clearTour) {
			tour.clear();
		}
		PathFollower.clear();
		PathPlanner.cancel();
		setState(EngineState.PLANNING);
	}

	public static void beginTour(List<BlockPos> stops, String label) {
		tour.clear();
		if (stops == null || stops.isEmpty()) {
			return;
		}
		for (int i = 1; i < stops.size(); i++) {
			tour.addLast(stops.get(i));
		}
		BlockPos first = stops.get(0);
		beginGoto(first.getX(), first.getY(), first.getZ(), label, false);
	}

	private static boolean advanceTour(Minecraft mc) {
		if (tour.isEmpty()) {
			return false;
		}
		BlockPos next = tour.pollFirst();
		if (next == null) {
			return false;
		}
		beginGoto(next.getX(), next.getY(), next.getZ(), "tour " + next.getX() + " " + next.getZ(), false);
		return true;
	}

	public static void pause() {
		if (state != EngineState.PAUSED) {
			resumeAt = state;
		}
		setState(EngineState.PAUSED);
	}

	public static void resume() {
		if (state == EngineState.PAUSED) {
			setState(resumeAt == EngineState.PAUSED ? EngineState.IDLE : resumeAt);
		}
	}

	public static void cancel(Minecraft mc) {
		OreMiner.release(mc);
		PathFollower.clear();
		PathPlanner.cancel();
		idle();
	}

	public static void fail(String reason) {
		lastError = reason == null ? "error" : reason;
		PathFollower.clear();
		PathPlanner.cancel();
		setState(EngineState.ERROR);
	}

	public static void idle() {
		job = Job.NONE;
		command = "";
		gotoTarget = null;
		gotoLabel = "";
		plannedFor = null;
		skipPathFor = null;
		tour.clear();
		headingTicks = 0;
		replanCount = 0;
		planTicks = 0;
		noProgress = 0;
		identicalPlans = 0;
		PathFollower.clear();
		PathPlanner.cancel();
		setState(EngineState.IDLE);
	}

	public static void reset() {
		idle();
		lastError = "";
		SafetyEngine.reset();
		PathPlanner.reset();
		PathFollower.reset();
	}

	private static void setState(EngineState next) {
		state = EngineRules.require(state, next);
	}

	private static boolean near(LocalPlayer player, BlockPos pos, double r) {
		double dx = player.getX() - (pos.getX() + 0.5);
		double dz = player.getZ() - (pos.getZ() + 0.5);
		return dx * dx + dz * dz <= r * r && Math.abs(player.getY() - pos.getY()) < 2.5;
	}

	public static EngineState state() {
		return state;
	}

	public static Job job() {
		return job;
	}

	public static boolean driving() {
		return job != Job.NONE
			&& state != EngineState.IDLE
			&& state != EngineState.ERROR
			&& state != EngineState.COMPLETED
			&& state != EngineState.PAUSED;
	}

	public static String command() {
		return command;
	}

	public static String lastError() {
		return lastError;
	}

	public static int replanCount() {
		return replanCount;
	}

	public static BlockPos gotoTarget() {
		return gotoTarget;
	}

	public static String stateKey() {
		return "minepilot.engine." + state.name();
	}
}
