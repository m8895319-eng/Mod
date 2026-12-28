package com.minepilot.oreminer;

import com.minepilot.logic.OreKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Resolves ores from vanilla paths and the common `c:ores` tag (other mods).
 */
public final class OreLookup {
	private static final TagKey<Block> COMMON_ORES = TagKey.create(
		Registries.BLOCK,
		Identifier.fromNamespaceAndPath("c", "ores")
	);

	private OreLookup() {
	}

	public static OreKind of(BlockState state) {
		if (state == null || state.isAir()) {
			return null;
		}
		String path = path(state);
		OreKind kind = OreKind.ofPath(path);
		if (kind != null) {
			return kind;
		}
		if (state.is(COMMON_ORES)) {
			return OreKind.OTHER;
		}
		return null;
	}

	public static boolean matchesDrop(OreKind kind, ItemStack stack) {
		if (kind == null || stack == null || stack.isEmpty()) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return kind.matchesDropPath(id == null ? "" : id.getPath());
	}

	public static String path(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id == null ? "" : id.getPath();
	}
}
