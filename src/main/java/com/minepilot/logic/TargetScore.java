package com.minepilot.logic;

/**
 * Ranks ore candidates. Higher is better.
 */
public final class TargetScore {
	private TargetScore() {
	}

	public static double score(SearchStrategy strategy, int priority, double distance, int dy) {
		int p = Math.max(1, Math.min(5, priority));
		double dist = Math.max(0.0, distance);
		int rise = Math.abs(dy);
		return switch (strategy) {
			case NEAREST -> -dist * 100.0 + p;
			case PRIORITY -> p * 1000.0 - dist * 4.0 - rise * 6.0;
			case VEIN -> p * 20.0 - dist * 5.0 - rise * 8.0;
			case BALANCED -> p * 40.0 - dist * 3.0 - rise * 8.0;
			case PATH_COST -> -dist * 20.0 - rise * 15.0 + p * 2.0;
		};
	}

	public static boolean better(double candidate, double current) {
		return candidate > current;
	}
}
