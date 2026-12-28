package com.minepilot.gui;

import net.minecraft.network.chat.Component;

public final class Texts {
	private Texts() {
	}

	public static String t(String key) {
		return Component.translatable(key).getString();
	}

	public static String t(String key, Object... args) {
		return Component.translatable(key, args).getString();
	}
}
