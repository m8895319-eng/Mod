package com.minepilot.logic;

/**
 * Ore families identified by block/item id path. No Minecraft types so tests can run on the JVM.
 */
public enum OreKind {
	COAL("coal", 0xFF6B6B6B, "coal_ore", 2),
	IRON("iron", 0xFFD0B09A, "iron_ore", 3),
	COPPER("copper", 0xFFE07A4A, "copper_ore", 2),
	GOLD("gold", 0xFFE8C547, "gold_ore", 3),
	REDSTONE("redstone", 0xFFE03D3D, "redstone_ore", 2),
	LAPIS("lapis", 0xFF3B6FDB, "lapis_ore", 2),
	DIAMOND("diamond", 0xFF5EEAD4, "diamond_ore", 5),
	EMERALD("emerald", 0xFF3DDC84, "emerald_ore", 4),
	QUARTZ("quartz", 0xFFE8E6E1, "quartz_ore", 2),
	DEBRIS("debris", 0xFF7A4A3A, "ancient_debris", 5),
	OTHER("other", 0xFF9AA3B2, null, 1);

	public final String id;
	public final int accent;
	public final String pathFragment;
	public final int defaultPriority;

	OreKind(String id, int accent, String pathFragment, int defaultPriority) {
		this.id = id;
		this.accent = accent;
		this.pathFragment = pathFragment;
		this.defaultPriority = defaultPriority;
	}

	public String translationKey() {
		return "minepilot.ore." + id;
	}

	public boolean matchesBlockPath(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		if (this == OTHER) {
			return (path.contains("_ore") || path.endsWith("ore") || path.equals("ancient_debris"))
				&& ofPath(path) == OTHER;
		}
		if (pathFragment != null && path.contains(pathFragment)) {
			return true;
		}
		return false;
	}

	public boolean matchesDropPath(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		if (path.contains("pickaxe") || path.contains("sword") || path.contains("shovel")
			|| path.contains("axe") || path.contains("hoe") || path.contains("_block")) {
			return false;
		}
		return switch (this) {
			case COAL -> path.equals("coal") || path.contains("coal_ore");
			case IRON -> path.equals("raw_iron") || path.contains("iron_ore");
			case COPPER -> path.equals("raw_copper") || path.contains("copper_ore");
			case GOLD -> path.equals("raw_gold") || path.contains("gold_ore");
			case REDSTONE -> path.equals("redstone") || path.contains("redstone_ore");
			case LAPIS -> path.equals("lapis_lazuli") || path.contains("lapis_ore");
			case DIAMOND -> path.equals("diamond") || path.contains("diamond_ore");
			case EMERALD -> path.equals("emerald") || path.contains("emerald_ore");
			case QUARTZ -> path.equals("quartz") || path.contains("quartz_ore");
			case DEBRIS -> path.equals("ancient_debris") || path.equals("netherite_scrap");
			case OTHER -> (path.contains("_ore") || path.startsWith("raw_")) && ofPath(path) == OTHER;
		};
	}

	public static OreKind ofPath(String path) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		for (OreKind kind : values()) {
			if (kind != OTHER && kind.pathFragment != null && path.contains(kind.pathFragment)) {
				return kind;
			}
		}
		if (path.contains("_ore") || path.endsWith("ore") || path.equals("ancient_debris")) {
			return OTHER;
		}
		return null;
	}
}
