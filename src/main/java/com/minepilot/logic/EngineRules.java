package com.minepilot.logic;

/**
 * Explicit state-machine transitions for MineEngine.
 */
public final class EngineRules {
	private EngineRules() {
	}

	public static boolean canTransition(EngineState from, EngineState to) {
		if (from == null || to == null) {
			return false;
		}
		if (from == to) {
			return true;
		}
		return switch (from) {
			case IDLE -> to == EngineState.SEARCHING || to == EngineState.PLANNING
				|| to == EngineState.PAUSED || to == EngineState.ERROR;
			case SEARCHING -> to == EngineState.PLANNING || to == EngineState.NAVIGATING
				|| to == EngineState.MINING || to == EngineState.COLLECTING
				|| to == EngineState.IDLE || to == EngineState.ERROR
				|| to == EngineState.COMPLETED || to == EngineState.PAUSED
				|| to == EngineState.SEARCHING;
			case PLANNING -> to == EngineState.NAVIGATING || to == EngineState.REPLANNING
				|| to == EngineState.SEARCHING || to == EngineState.MINING
				|| to == EngineState.COMPLETED || to == EngineState.ERROR
				|| to == EngineState.PAUSED || to == EngineState.IDLE;
			case NAVIGATING -> to == EngineState.MINING || to == EngineState.REPLANNING
				|| to == EngineState.COLLECTING || to == EngineState.COMPLETED
				|| to == EngineState.PLANNING || to == EngineState.ERROR
				|| to == EngineState.PAUSED || to == EngineState.SEARCHING
				|| to == EngineState.IDLE;
			case MINING -> to == EngineState.COLLECTING || to == EngineState.REPLANNING
				|| to == EngineState.NAVIGATING || to == EngineState.PLANNING
				|| to == EngineState.SEARCHING || to == EngineState.COMPLETED
				|| to == EngineState.ERROR || to == EngineState.PAUSED
				|| to == EngineState.IDLE;
			case COLLECTING -> to == EngineState.SEARCHING || to == EngineState.PLANNING
				|| to == EngineState.NAVIGATING || to == EngineState.MINING
				|| to == EngineState.COMPLETED || to == EngineState.PAUSED
				|| to == EngineState.ERROR || to == EngineState.IDLE;
			case REPLANNING -> to == EngineState.PLANNING || to == EngineState.NAVIGATING
				|| to == EngineState.SEARCHING || to == EngineState.MINING
				|| to == EngineState.COLLECTING || to == EngineState.COMPLETED
				|| to == EngineState.ERROR || to == EngineState.PAUSED
				|| to == EngineState.IDLE;
			case PAUSED -> to == EngineState.IDLE || to == EngineState.SEARCHING
				|| to == EngineState.PLANNING || to == EngineState.NAVIGATING
				|| to == EngineState.MINING || to == EngineState.COLLECTING
				|| to == EngineState.REPLANNING || to == EngineState.ERROR
				|| to == EngineState.COMPLETED;
			case ERROR -> to == EngineState.IDLE || to == EngineState.PAUSED
				|| to == EngineState.SEARCHING || to == EngineState.PLANNING;
			case COMPLETED -> to == EngineState.IDLE || to == EngineState.SEARCHING
				|| to == EngineState.PLANNING || to == EngineState.PAUSED;
		};
	}

	public static EngineState require(EngineState from, EngineState to) {
		return canTransition(from, to) ? to : from;
	}
}
