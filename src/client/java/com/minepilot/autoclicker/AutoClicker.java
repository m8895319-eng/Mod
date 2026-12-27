package com.minepilot.autoclicker;

import com.minepilot.config.MinePilotConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Pulses or holds the vanilla attack/use key mappings so mining and
 * interacting go through Minecraft's own input path.
 */
public final class AutoClicker {
	private static int delayLeft;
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

		KeyMapping mapping = config.autoClickerLeft ? mc.options.keyAttack : mc.options.keyUse;
		if (config.autoClickerHold) {
			mapping.setDown(true);
			holding = true;
			pulseDown = false;
			return;
		}

		if (pulseDown) {
			mapping.setDown(false);
			pulseDown = false;
			delayLeft = Math.max(0, config.autoClickerDelayTicks);
			return;
		}

		if (delayLeft > 0) {
			delayLeft--;
			return;
		}

		mapping.setDown(true);
		pulseDown = true;
		holding = true;
		int cps = Math.max(1, config.autoClickerCps);
		delayLeft = Math.max(0, (20 / cps) - 1);
	}

	public static void release(Minecraft mc) {
		if (!holding) {
			return;
		}
		mc.options.keyAttack.setDown(false);
		mc.options.keyUse.setDown(false);
		holding = false;
		pulseDown = false;
		delayLeft = 0;
	}

	public static boolean isActive() {
		return MinePilotConfig.INSTANCE.autoClickerEnabled;
	}
}
