package com.minepilot.logic;

/**
 * Diagnoses a stuck miner and picks the next fallback. No Minecraft types.
 */
public final class SelfCheckRules {
	private SelfCheckRules() {
	}

	public enum Symptom {
		OK,
		WALK_BLOCKED,
		NO_MOVE,
		AIM_MISS,
		MINE_STUCK,
		NO_TOOL,
		NO_TARGET
	}

	public enum Plan {
		KEEP,
		SIDESTEP,
		JUMP,
		TUNNEL,
		REAIM,
		RELAX_TOOL,
		WIDEN,
		NEXT_STRATEGY,
		ABANDON,
		RESCAN
	}

	public static Plan next(Symptom symptom, int attempt) {
		if (symptom == null || symptom == Symptom.OK) {
			return Plan.KEEP;
		}
		int a = Math.max(0, attempt);
		return switch (symptom) {
			case WALK_BLOCKED -> a == 0 ? Plan.SIDESTEP : a == 1 ? Plan.JUMP : a == 2 ? Plan.TUNNEL : Plan.ABANDON;
			case NO_MOVE -> a == 0 ? Plan.JUMP : a == 1 ? Plan.SIDESTEP : a == 2 ? Plan.TUNNEL : Plan.ABANDON;
			case AIM_MISS -> a < 2 ? Plan.REAIM : a < 4 ? Plan.TUNNEL : Plan.ABANDON;
			case MINE_STUCK -> a == 0 ? Plan.RELAX_TOOL : a == 1 ? Plan.TUNNEL : Plan.ABANDON;
			case NO_TOOL -> a == 0 ? Plan.RELAX_TOOL : Plan.ABANDON;
			case NO_TARGET -> a == 0 ? Plan.WIDEN : a == 1 ? Plan.NEXT_STRATEGY : Plan.RESCAN;
			case OK -> Plan.KEEP;
		};
	}

	public static SearchStrategy nextStrategy(SearchStrategy current) {
		if (current == null) {
			return SearchStrategy.BALANCED;
		}
		return switch (current) {
			case NEAREST -> SearchStrategy.BALANCED;
			case BALANCED -> SearchStrategy.PRIORITY;
			case PRIORITY -> SearchStrategy.VEIN;
			case VEIN -> SearchStrategy.PATH_COST;
			case PATH_COST -> SearchStrategy.NEAREST;
		};
	}

	public static int lookCap(boolean boosted) {
		return boosted ? 18 : 7;
	}

	public static int failCooldown(int attempt) {
		return 60 + Math.min(4, Math.max(0, attempt)) * 30;
	}

	public static int widenRadius(int configured, int max) {
		return Math.max(configured, max);
	}

	public static boolean progress(boolean moved, boolean brokeBlock, boolean aimed) {
		return moved || brokeBlock || aimed;
	}
}
