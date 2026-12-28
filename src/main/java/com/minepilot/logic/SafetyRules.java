package com.minepilot.logic;

public final class SafetyRules {
	private SafetyRules() {
	}

	public static boolean isHazardPath(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		return path.equals("lava") || path.equals("fire") || path.equals("soul_fire")
			|| path.equals("magma_block") || path.equals("powder_snow") || path.equals("cactus")
			|| path.equals("wither_rose") || path.contains("campfire");
	}

	public static boolean isDrop(boolean aheadAir, boolean belowAir, boolean below2Air) {
		return aheadAir && belowAir && below2Air;
	}
}
