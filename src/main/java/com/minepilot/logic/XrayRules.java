package com.minepilot.logic;

/**
 * Which block id paths X-ray hides. Never ores, chests, or fluids.
 */
public final class XrayRules {
	private XrayRules() {
	}

	public static boolean hide(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		if (OreKind.ofPath(path) != null) {
			return false;
		}
		if (path.contains("_ore") || path.endsWith("ore") || path.equals("ancient_debris")) {
			return false;
		}
		if (FillerBlocks.isProtected(path)) {
			return false;
		}
		if (path.contains("chest") || path.contains("spawner") || path.contains("portal")
			|| path.contains("glass") || path.contains("leaves") || path.contains("water")
			|| path.contains("lava") || path.equals("fire") || path.equals("air")
			|| path.contains("torch") || path.contains("lantern")) {
			return false;
		}
		if (FillerBlocks.isFiller(path)) {
			return true;
		}
		return path.contains("stone") || path.contains("deepslate") || path.contains("netherrack")
			|| path.contains("dirt") || path.contains("sand") || path.contains("gravel")
			|| path.contains("nylium") || path.contains("basalt") || path.contains("blackstone")
			|| path.contains("tuff") || path.contains("calcite") || path.contains("dripstone")
			|| path.contains("terracotta") || path.contains("clay") || path.contains("moss")
			|| path.equals("end_stone") || path.contains("infested") || path.contains("silt")
			|| path.equals("mud") || path.equals("packed_mud");
	}
}
