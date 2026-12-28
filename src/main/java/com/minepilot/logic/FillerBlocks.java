package com.minepilot.logic;

/**
 * Blocks the miner may tunnel through. Never chests, other ores, or player valuables.
 */
public final class FillerBlocks {
	private FillerBlocks() {
	}

	public static boolean isProtected(String path) {
		if (path == null || path.isEmpty()) {
			return true;
		}
		return path.contains("chest") || path.contains("barrel") || path.contains("shulker")
			|| path.contains("spawner") || path.contains("vault") || path.contains("furnace")
			|| path.contains("table") || path.contains("hopper") || path.contains("anvil")
			|| path.contains("beacon") || path.contains("bed") || path.contains("door")
			|| path.contains("portal") || path.contains("obsidian") || path.contains("amethyst")
			|| path.contains("budding") || path.contains("command") || path.contains("gilded")
			|| path.contains("ancient") || path.contains("debris") || path.contains("spawner")
			|| path.contains("bedrock") || path.contains("barrier") || path.contains("end_portal");
	}

	public static boolean isFiller(String path) {
		if (isProtected(path)) {
			return false;
		}
		if (OreKind.ofPath(path) != null) {
			return false;
		}
		return path.equals("stone") || path.equals("cobblestone") || path.equals("dirt")
			|| path.equals("grass_block") || path.equals("gravel") || path.equals("sand")
			|| path.equals("red_sand") || path.equals("granite") || path.equals("diorite")
			|| path.equals("andesite") || path.equals("tuff") || path.equals("calcite")
			|| path.equals("netherrack") || path.equals("end_stone") || path.equals("clay")
			|| path.equals("soul_sand") || path.equals("soul_soil") || path.equals("smooth_basalt")
			|| path.equals("dripstone_block") || path.equals("cobbled_deepslate")
			|| (path.contains("deepslate") && !path.contains("ore"))
			|| path.contains("basalt") || path.equals("blackstone")
			|| path.contains("nylium") || path.contains("sandstone")
			|| path.contains("terracotta") || path.contains("cobble")
			|| path.equals("packed_mud") || path.equals("mud")
			|| (path.endsWith("_stone") && !path.contains("infested"));
	}
}
