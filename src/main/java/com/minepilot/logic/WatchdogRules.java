package com.minepilot.logic;

public final class WatchdogRules {
	private WatchdogRules() {
	}

	public static boolean stalled(int ticksNoProgress, int limit) {
		return ticksNoProgress >= Math.max(20, limit);
	}

	public static boolean replanStorm(int replans, int limit) {
		return replans >= Math.max(2, limit);
	}

	public static boolean planningTooLong(int planTicks, int limit) {
		return planTicks >= Math.max(5, limit);
	}

	public static boolean loopedPath(int identicalPlans, int limit) {
		return identicalPlans >= Math.max(2, limit);
	}

	public static int defaultStallTicks() {
		return 80;
	}

	public static int defaultReplanLimit() {
		return 6;
	}

	public static int defaultPlanTicks() {
		return 40;
	}
}
