package com.minepilot.logic;

public final class ToolRules {
	private ToolRules() {
	}

	public static boolean isToolPath(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		return path.contains("pickaxe")
			|| path.contains("shovel")
			|| path.contains("shears")
			|| path.contains("hoe")
			|| path.endsWith("_axe")
			|| path.equals("axe");
	}

	public static String family(String path) {
		if (path.contains("pickaxe")) {
			return "pickaxe";
		}
		if (path.contains("shovel")) {
			return "shovel";
		}
		if (path.contains("hoe")) {
			return "hoe";
		}
		if (path.contains("shears")) {
			return "shears";
		}
		if (path.endsWith("_axe") || path.equals("axe")) {
			return "axe";
		}
		return "none";
	}

	public static int materialRank(String path) {
		if (path.contains("netherite")) {
			return 5;
		}
		if (path.contains("diamond")) {
			return 4;
		}
		if (path.contains("iron")) {
			return 3;
		}
		if (path.contains("stone") || path.contains("copper")) {
			return 2;
		}
		if (path.contains("gold") || path.contains("wood") || path.contains("wooden")) {
			return 1;
		}
		return 3;
	}

	public static int preferredRank(String preferred) {
		if (preferred == null) {
			return 0;
		}
		return switch (preferred.toLowerCase()) {
			case "netherite" -> 5;
			case "diamond" -> 4;
			case "iron" -> 3;
			case "stone" -> 2;
			default -> 0;
		};
	}

	/**
	 * Higher is better. Enchanted tools are skipped when not allowed if a non-enchanted exists
	 * (caller should not pass them). Remaining durability is 0–100.
	 */
	public static double score(double miningSpeed, int remainingPercent, boolean preferDurability,
			boolean enchanted, boolean allowEnchanted, int materialRank, int preferredRank) {
		if (!allowEnchanted && enchanted) {
			return Double.NEGATIVE_INFINITY;
		}
		double speed = Math.max(0.0, miningSpeed);
		double durability = Math.max(0, Math.min(100, remainingPercent));
		double prefer = preferDurability ? durability : (100.0 - durability * 0.15);
		double material = materialRank * 8.0;
		if (preferredRank > 0 && materialRank == preferredRank) {
			material += 40.0;
		}
		return speed * 100.0 + prefer + material;
	}

	public static boolean belowThreshold(int remainingPercent, int threshold) {
		return remainingPercent <= Math.max(1, Math.min(50, threshold));
	}
}
