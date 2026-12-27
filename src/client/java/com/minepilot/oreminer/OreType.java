package com.minepilot.oreminer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Player-selectable ore families. Tags are resolved by vanilla id so we
 * do not depend on BlockTags field names that moved in 26.3.
 */
public enum OreType {
	COAL("coal", 0xFF3A3A3A, "coal_ores", "coal_ore"),
	IRON("iron", 0xFFD8B4A0, "iron_ores", "iron_ore"),
	COPPER("copper", 0xFFE07A4A, "copper_ores", "copper_ore"),
	GOLD("gold", 0xFFE8C547, "gold_ores", "gold_ore"),
	REDSTONE("redstone", 0xFFE03D3D, "redstone_ores", "redstone_ore"),
	LAPIS("lapis", 0xFF3B6FDB, "lapis_ores", "lapis_ore"),
	DIAMOND("diamond", 0xFF5EEAD4, "diamond_ores", "diamond_ore"),
	EMERALD("emerald", 0xFF3DDC84, "emerald_ores", "emerald_ore"),
	QUARTZ("quartz", 0xFFE8E6E1, "quartz_ores", "quartz_ore"),
	DEBRIS("debris", 0xFF7A4A3A, null, "ancient_debris"),
	OTHER("other", 0xFF9AA3B2, "ores", null);

	public static final TagKey<Block> CONVENTIONAL_ORES =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

	public final String id;
	public final int accent;
	private final TagKey<Block> vanillaTag;
	private final String pathFragment;

	OreType(String id, int accent, String vanillaTagPath, String pathFragment) {
		this.id = id;
		this.accent = accent;
		this.vanillaTag = vanillaTagPath == null
			? null
			: TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", vanillaTagPath));
		this.pathFragment = pathFragment;
	}

	public String translationKey() {
		return "minepilot.ore." + id;
	}

	public boolean matches(BlockState state) {
		return switch (this) {
			case QUARTZ -> state.is(Blocks.NETHER_QUARTZ_ORE) || tagged(state, vanillaTag) || pathContains(state, pathFragment);
			case DEBRIS -> state.is(Blocks.ANCIENT_DEBRIS) || pathContains(state, pathFragment);
			case OTHER -> isOtherOre(state);
			default -> tagged(state, vanillaTag) || (pathFragment != null && pathContains(state, pathFragment));
		};
	}

	public static OreType of(BlockState state) {
		for (OreType type : values()) {
			if (type != OTHER && type.matches(state)) {
				return type;
			}
		}
		return isOtherOre(state) ? OTHER : null;
	}

	private static boolean isOtherOre(BlockState state) {
		if (state.isAir()) {
			return false;
		}
		for (OreType type : values()) {
			if (type != OTHER && type.matches(state)) {
				return false;
			}
		}
		if (tagged(state, CONVENTIONAL_ORES)) {
			return true;
		}
		String path = path(state);
		return path.contains("_ore") || path.endsWith("ore");
	}

	private static boolean tagged(BlockState state, TagKey<Block> tag) {
		return tag != null && state.is(tag);
	}

	private static boolean pathContains(BlockState state, String fragment) {
		return fragment != null && path(state).contains(fragment);
	}

	private static String path(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id == null ? "" : id.getPath();
	}
}
