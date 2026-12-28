package com.minepilot.logic;

/**
 * Stop after N ore blocks. Finish the current block (and loot) first.
 */
public final class QuotaRules {
	private QuotaRules() {
	}

	public static boolean reached(boolean enabled, int mined, int amount) {
		return enabled && mined >= Math.max(1, amount);
	}

	public static boolean shouldStartNewTarget(boolean enabled, int mined, int amount) {
		return !reached(enabled, mined, amount);
	}
}
