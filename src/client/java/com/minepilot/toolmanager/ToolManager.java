package com.minepilot.toolmanager;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Swaps a dying or unsuitable tool for a better one in the inventory
 * using vanilla container clicks so the server stays in sync.
 */
public final class ToolManager {
	private static final int PLAYER_INV_SLOTS = 36;

	private ToolManager() {
	}

	public static boolean ensureReady(Minecraft mc, BlockState targetBlock) {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.toolSwapEnabled) {
			return true;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null) {
			return true;
		}

		ItemStack held = player.getMainHandItem();
		boolean heldBroken = isBelowThreshold(held, config.durabilityThreshold);
		boolean wrongTool = config.matchToolToBlock
			&& targetBlock != null
			&& isTool(held)
			&& miningSpeed(held, targetBlock) <= 1.0F;

		if (!heldBroken && !wrongTool && isTool(held)) {
			return true;
		}
		if (!heldBroken && targetBlock == null) {
			return true;
		}

		int best = findBestSlot(player, targetBlock, config);
		if (best < 0) {
			if (heldBroken || (targetBlock != null && (held.isEmpty() || wrongTool))) {
				AutomationController.notify(mc, "minepilot.notify.no_tool");
				return false;
			}
			return true;
		}
		if (best != player.getInventory().getSelectedSlot()) {
			swapTo(mc, player, best);
		}
		return true;
	}

	public static String heldLabel(LocalPlayer player) {
		if (player == null) {
			return "—";
		}
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty()) {
			return "Empty";
		}
		String name = stack.getHoverName().getString();
		if (stack.isDamageableItem()) {
			return name + "  " + remainingPercent(stack) + "%";
		}
		return name;
	}

	public static int remainingPercent(ItemStack stack) {
		if (!stack.isDamageableItem()) {
			return 100;
		}
		int max = Math.max(1, stack.getMaxDamage());
		return Math.max(0, (max - stack.getDamageValue()) * 100 / max);
	}

	private static boolean isBelowThreshold(ItemStack stack, int threshold) {
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return false;
		}
		return remainingPercent(stack) <= threshold;
	}

	private static int findBestSlot(LocalPlayer player, BlockState target, MinePilotConfig config) {
		Inventory inventory = player.getInventory();
		int bestSlot = -1;
		double bestScore = Double.NEGATIVE_INFINITY;
		ItemStack held = player.getMainHandItem();
		ToolFamily family = familyOf(held);

		for (int slot = 0; slot < PLAYER_INV_SLOTS; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!isTool(stack) || isBelowThreshold(stack, config.durabilityThreshold)) {
				continue;
			}
			if (target == null && family != ToolFamily.NONE && familyOf(stack) != family) {
				continue;
			}
			double score = score(stack, target, config);
			if (score > bestScore) {
				bestScore = score;
				bestSlot = slot;
			}
		}
		return bestSlot;
	}

	private static double score(ItemStack stack, BlockState target, MinePilotConfig config) {
		double speed = target == null ? 1.0 : miningSpeed(stack, target);
		double durability = remainingPercent(stack);
		double prefer = config.preferHighestDurability ? durability : (100.0 - durability * 0.15);
		return speed * 100.0 + prefer;
	}

	private static float miningSpeed(ItemStack stack, BlockState state) {
		if (stack.isEmpty() || state == null) {
			return 1.0F;
		}
		return stack.getDestroySpeed(state);
	}

	private static void swapTo(Minecraft mc, LocalPlayer player, int slot) {
		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		if (slot == selected) {
			return;
		}
		if (slot >= 0 && slot < 9) {
			inventory.setSelectedSlot(slot);
			return;
		}
		// InventoryMenu: 9-35 main inventory, 36-44 hotbar.
		int containerSlot = slot;
		mc.gameMode.handleContainerInput(
			player.containerMenu.containerId,
			containerSlot,
			selected,
			ContainerInput.SWAP,
			player
		);
	}

	private static final TagKey<Item> PICKAXES = itemTag("pickaxes");
	private static final TagKey<Item> AXES = itemTag("axes");
	private static final TagKey<Item> SHOVELS = itemTag("shovels");
	private static final TagKey<Item> HOES = itemTag("hoes");

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", path));
	}

	public static boolean isTool(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.is(PICKAXES) || stack.is(AXES) || stack.is(SHOVELS) || stack.is(HOES) || stack.is(Items.SHEARS)) {
			return true;
		}
		String path = itemPath(stack);
		return path.contains("pickaxe")
			|| path.contains("shovel")
			|| path.contains("shears")
			|| path.contains("hoe")
			|| path.endsWith("_axe")
			|| path.equals("axe");
	}

	private static ToolFamily familyOf(ItemStack stack) {
		String path = itemPath(stack);
		if (stack.is(PICKAXES) || path.contains("pickaxe")) {
			return ToolFamily.PICKAXE;
		}
		if (stack.is(AXES) || path.endsWith("_axe") || path.equals("axe")) {
			return ToolFamily.AXE;
		}
		if (stack.is(SHOVELS) || path.contains("shovel")) {
			return ToolFamily.SHOVEL;
		}
		if (stack.is(HOES) || path.contains("hoe")) {
			return ToolFamily.HOE;
		}
		if (stack.is(Items.SHEARS) || path.contains("shears")) {
			return ToolFamily.SHEARS;
		}
		return ToolFamily.NONE;
	}

	private static String itemPath(ItemStack stack) {
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return id == null ? "" : id.getPath();
	}

	private enum ToolFamily {
		NONE, PICKAXE, AXE, SHOVEL, HOE, SHEARS
	}
}
