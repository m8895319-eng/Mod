package com.minepilot.oreminer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ore families identified by block id path. Cheap enough to call while scanning.
 */
public enum OreType {
	COAL("coal", 0xFF3A3A3A, "coal_ore"),
	IRON("iron", 0xFFD8B4A0, "iron_ore"),
	COPPER("copper", 0xFFE07A4A, "copper_ore"),
	GOLD("gold", 0xFFE8C547, "gold_ore"),
	REDSTONE("redstone", 0xFFE03D3D, "redstone_ore"),
	LAPIS("lapis", 0xFF3B6FDB, "lapis_ore"),
	DIAMOND("diamond", 0xFF5EEAD4, "diamond_ore"),
	EMERALD("emerald", 0xFF3DDC84, "emerald_ore"),
	QUARTZ("quartz", 0xFFE8E6E1, "quartz_ore"),
	DEBRIS("debris", 0xFF7A4A3A, "ancient_debris"),
	OTHER("other", 0xFF9AA3B2, null);

	public final String id;
	public final int accent;
	private final String pathFragment;

	OreType(String id, int accent, String pathFragment) {
		this.id = id;
		this.accent = accent;
		this.pathFragment = pathFragment;
	}

	public String translationKey() {
		return "minepilot.ore." + id;
	}

	public boolean matches(BlockState state) {
		return of(state) == this;
	}

	/** True only for this ore's drops — not tools, blocks, or other minerals. */
	public boolean matchesDrop(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (id == null) {
			return false;
		}
		String path = id.getPath();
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
			case OTHER -> (path.contains("_ore") || path.endsWith("ore") || path.startsWith("raw_"))
				&& !path.contains("pickaxe") && !path.contains("sword") && !path.contains("block");
		};
	}

	public static OreType of(BlockState state) {
		if (state.isAir()) {
			return null;
		}
		String path = path(state);
		if (path.isEmpty()) {
			return null;
		}
		for (OreType type : values()) {
			if (type.pathFragment != null && path.contains(type.pathFragment)) {
				return type;
			}
		}
		if (path.contains("_ore") || path.endsWith("ore")) {
			return OTHER;
		}
		return null;
	}

	private static String path(BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id == null ? "" : id.getPath();
	}
}
