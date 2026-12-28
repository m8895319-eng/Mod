package com.minepilot.logic;

/**
 * Walk/dig refusals for lava, void, walls, and stuck detection.
 */
public final class PathingRules {
	private PathingRules() {
	}

	public static boolean canStep(
		boolean cellUnsafe,
		boolean solidStep,
		boolean solidHead,
		boolean solidCeiling,
		boolean dropVoid,
		boolean floorHazard,
		boolean belowWorld,
		boolean riseUnsafe
	) {
		if (belowWorld || cellUnsafe || floorHazard) {
			return false;
		}
		if (solidStep && solidHead) {
			return false;
		}
		if (solidStep) {
			return !solidCeiling && !riseUnsafe;
		}
		return !dropVoid;
	}

	public static boolean avoidBreakFiller(boolean wantedOre, boolean adjacentLava) {
		return !wantedOre && adjacentLava;
	}

	public static boolean stuck(int ticksWithoutProgress, int limit) {
		return ticksWithoutProgress >= Math.max(1, limit);
	}
}
