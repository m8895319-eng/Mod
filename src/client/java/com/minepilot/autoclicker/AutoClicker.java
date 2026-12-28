package com.minepilot.autoclicker;

import com.minepilot.config.MinePilotConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Stand-alone clicker: holds or pulses the vanilla attack/use key on
 * whatever the crosshair is already pointing at. Does not walk or aim.
 */
public final class AutoClicker {
	private static int cooldown;
	private static boolean pulseDown;
	private static boolean holding;

	private AutoClicker() {
	}

	public static void tick(Minecraft mc, boolean allow) {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!allow || !config.autoClickerEnabled || mc.player == null || mc.gui.screen() != null) {
			release(mc);
			return;
		}
		if (mc.player.isDeadOrDying()) {
			release(mc);
			return;
		}

		KeyMapping mapping = config.autoClickerLeft ? mc.options.keyAttack : mc.options.keyUse;
		if (config.autoClickerHold) {
			mapping.setDown(true);
			holding = true;
			pulseDown = false;
			cooldown = 0;
			return;
		}

		if (pulseDown) {
			mapping.setDown(false);
			pulseDown = false;
			int period = Math.max(0, (20 / Math.max(1, config.autoClickerCps)) - 1);
			cooldown = period + Math.max(0, config.autoClickerDelayTicks);
			return;
		}

		if (cooldown > 0) {
			cooldown--;
			return;
		}

		mapping.setDown(true);
		pulseDown = true;
		holding = true;
	}

	public static void release(Minecraft mc) {
		if (!holding) {
			return;
		}
		mc.options.keyAttack.setDown(false);
		mc.options.keyUse.setDown(false);
		holding = false;
		pulseDown = false;
		cooldown = 0;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.autoClickerEnabled;
	}

	public static String modeLabel() {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.autoClickerEnabled) {
			return net.minecraft.network.chat.Component.translatable("minepilot.clicker.off").getString();
		}
		if (config.autoClickerHold) {
			return net.minecraft.network.chat.Component.translatable(config.autoClickerLeft ? "minepilot.clicker.hold_left" : "minepilot.clicker.hold_right").getString();
		}
		return net.minecraft.network.chat.Component.translatable(config.autoClickerLeft ? "minepilot.clicker.cps_left" : "minepilot.clicker.cps_right", config.autoClickerCps).getString();
	}
}
