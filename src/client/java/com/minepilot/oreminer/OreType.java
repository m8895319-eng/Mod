package com.minepilot.oreminer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Player-selectable ore families. Vanilla tags cover deepslate variants;
 * OTHER picks up conventional Fabric ore tags and leftover *_ore blocks.
 */
public enum OreType {
	COAL("coal", 0xFF3A3A3A),
	IRON("iron", 0xFFD8B4A0),
	COPPER("copper", 0xFFE07A4A),
	GOLD("gold", 0xFFE8C547),
	REDSTONE("redstone", 0xFFE03D3D),
	LAPIS("lapis", 0xFF3B6FDB),
	DIAMOND("diamond", 0xFF5EEAD4),
	EMERALD("emerald", 0xFF3DDC84),
	QUARTZ("quartz", 0xFFE8E6E1),
	DEBRIS("debris", 0xFF7A4A3A),
	OTHER("other", 0xFF9AA3B2);

	public static final TagKey<Block> CONVENTIONAL_ORES =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

	public final String id;
	public final int accent;

	OreType(String id, int accent) {
		this.id = id;
		this.accent = accent;
	}

	public String translationKey() {
		return "minepilot.ore." + id;
	}

	public boolean matches(BlockState state) {
		return switch (this) {
			case COAL -> state.is(BlockTags.COAL_ORES);
			case IRON -> state.is(BlockTags.IRON_ORES);
			case COPPER -> state.is(BlockTags.COPPER_ORES);
			case GOLD -> state.is(BlockTags.GOLD_ORES);
			case REDSTONE -> state.is(BlockTags.REDSTONE_ORES);
			case LAPIS -> state.is(BlockTags.LAPIS_ORES);
			case DIAMOND -> state.is(BlockTags.DIAMOND_ORES);
			case EMERALD -> state.is(BlockTags.EMERALD_ORES);
			case QUARTZ -> state.is(Blocks.NETHER_QUARTZ_ORE) || pathContains(state, "quartz_ore");
			case DEBRIS -> state.is(Blocks.ANCIENT_DEBRIS) || pathContains(state, "ancient_debris");
			case OTHER -> isOtherOre(state);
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
		if (state.is(CONVENTIONAL_ORES)) {
			return true;
		}
		String path = path(state);
		return path.contains("_ore") || path.endsWith("ore");
	}

	private static boolean pathContains(BlockState state, String fragment) {
		return path(state).contains(fragment);
	}

	private static String path(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id == null ? "" : id.getPath();
	}
}
