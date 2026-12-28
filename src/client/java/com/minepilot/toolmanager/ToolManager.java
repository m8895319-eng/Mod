package com.minepilot.toolmanager;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.logic.ToolRules;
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
 * Swaps a dying or unsuitable tool using vanilla container clicks.
 */
public final class ToolManager {
	private static final int PLAYER_INV_SLOTS = 36;
	private static int lastSwapTick;
	private static int lastSwapSlot = -1;

	private ToolManager() {
	}

	public static boolean ensureReady(Minecraft mc, BlockState targetBlock) {
		return ensureReady(mc, targetBlock, false);
	}

	public static boolean ensureReady(Minecraft mc, BlockState targetBlock, boolean relax) {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.toolSwapEnabled) {
			return true;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null) {
			return true;
		}

		ItemStack held = player.getMainHandItem();
		boolean heldBroken = ToolRules.belowThreshold(remainingPercent(held), config.durabilityThreshold);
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

		int best = findBestSlot(player, targetBlock, config, relax);
		if (best < 0 && !relax) {
			best = findBestSlot(player, targetBlock, config, true);
		}
		if (best < 0) {
			if (heldBroken || (targetBlock != null && (held.isEmpty() || wrongTool))) {
				AutomationController.notify(mc, "minepilot.notify.no_tool");
				return false;
			}
			return true;
		}
		int selected = player.getInventory().getSelectedSlot();
		if (best == selected) {
			return true;
		}
		if (best == lastSwapSlot && Math.abs(player.tickCount - lastSwapTick) < 10) {
			return true;
		}
		swapTo(mc, player, best);
		lastSwapSlot = best;
		lastSwapTick = player.tickCount;
		return true;
	}

	public static String heldLabel(LocalPlayer player) {
		if (player == null) {
			return "—";
		}
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty()) {
			return net.minecraft.network.chat.Component.translatable("minepilot.tool.empty").getString();
		}
		String name = stack.getHoverName().getString();
		if (stack.isDamageableItem()) {
			return name + "  " + remainingPercent(stack) + "%";
		}
		return name;
	}

	public static String spareLabel(LocalPlayer player) {
		if (player == null) {
			return "—";
		}
		int slot = findBestSlot(player, null, MinePilotConfig.INSTANCE, false);
		int selected = player.getInventory().getSelectedSlot();
		if (slot < 0 || slot == selected) {
			return net.minecraft.network.chat.Component.translatable("minepilot.tool.none").getString();
		}
		ItemStack stack = player.getInventory().getItem(slot);
		return stack.getHoverName().getString() + "  " + remainingPercent(stack) + "%";
	}

	public static int remainingPercent(ItemStack stack) {
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return 100;
		}
		int max = Math.max(1, stack.getMaxDamage());
		return Math.max(0, (max - stack.getDamageValue()) * 100 / max);
	}

	private static int findBestSlot(LocalPlayer player, BlockState target, MinePilotConfig config, boolean relax) {
		Inventory inventory = player.getInventory();
		int bestSlot = -1;
		double bestScore = Double.NEGATIVE_INFINITY;
		ItemStack held = player.getMainHandItem();
		String family = familyOf(held);
		int preferred = relax ? 0 : ToolRules.preferredRank(config.preferredMaterial);
		int threshold = relax ? 1 : config.durabilityThreshold;
		boolean allowEnchanted = relax || config.allowEnchantedTools;

		for (int slot = 0; slot < PLAYER_INV_SLOTS; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!isTool(stack) || ToolRules.belowThreshold(remainingPercent(stack), threshold)) {
				continue;
			}
			String path = itemPath(stack);
			if (!relax && target == null && !"none".equals(family) && !family.equals(ToolRules.family(path))) {
				continue;
			}
			boolean enchanted = stack.isEnchanted();
			double score = ToolRules.score(
				target == null ? 1.0 : miningSpeed(stack, target),
				remainingPercent(stack),
				config.preferHighestDurability,
				enchanted,
				allowEnchanted,
				ToolRules.materialRank(path),
				preferred
			);
			if (score > bestScore) {
				bestScore = score;
				bestSlot = slot;
			}
		}
		return bestSlot;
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
		return ToolRules.isToolPath(itemPath(stack));
	}

	private static String familyOf(ItemStack stack) {
		return ToolRules.family(itemPath(stack));
	}

	private static String itemPath(ItemStack stack) {
		if (stack.isEmpty()) {
			return "";
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return id == null ? "" : id.getPath();
	}
}
