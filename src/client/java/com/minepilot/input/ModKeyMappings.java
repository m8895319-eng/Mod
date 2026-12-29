package com.minepilot.input;

import com.minepilot.MinePilot;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

public final class ModKeyMappings {
	public static KeyMapping.Category CATEGORY;
	public static KeyMapping openMenu;
	public static KeyMapping toggleClicker;
	public static KeyMapping toggleMiner;
	public static KeyMapping pause;
	public static KeyMapping toggleHud;
	public static KeyMapping toggleEsp;
	public static KeyMapping toggleXray;

	private ModKeyMappings() {
	}

	public static void register() {
		CATEGORY = KeyMapping.Category.register(MinePilot.id("main"));
		openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.open",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_M,
			CATEGORY
		));
		toggleClicker = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.clicker",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_R,
			CATEGORY
		));
		toggleMiner = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.miner",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_G,
			CATEGORY
		));
		pause = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.pause",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_P,
			CATEGORY
		));
		toggleHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.hud",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_H,
			CATEGORY
		));
		toggleEsp = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.esp",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_O,
			CATEGORY
		));
		toggleXray = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.minepilot.xray",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_X,
			CATEGORY
		));
	}
}
