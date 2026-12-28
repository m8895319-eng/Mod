package com.minepilot.hud;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.gui.GuiTheme;
import com.minepilot.oreminer.OreMiner;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/**
 * Compact in-world overlay. Hidden with F1 and when the HUD toggle is off.
 */
public final class MinePilotHud {
	private MinePilotHud() {
	}

	public static void extract(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.hudEnabled || mc.player == null || mc.gui.hud.isHidden()) {
			return;
		}
		if (mc.gui.screen() != null) {
			return;
		}

		boolean active = config.autoClickerEnabled || config.oreMinerEnabled;
		if (!active && !AutomationController.paused) {
			return;
		}

		Font font = mc.font;
		int x = 8;
		int y = 8;
		int w = 148;
		int h = 46;

		float pulse = 1.0F;
		if (config.animations && active && !AutomationController.paused) {
			pulse = 0.75F + 0.25F * Mth.sin(System.currentTimeMillis() / 420.0F);
		}
		GuiTheme.fill(g, x, y, w, h, GuiTheme.PANEL);
		int accent = config.oreMinerEnabled ? GuiTheme.WARN : GuiTheme.ACCENT;
		GuiTheme.fill(g, x, y, 2, h, fade(accent, pulse));

		String mode = AutomationController.activeMode();
		GuiTheme.text(g, font, mode, x + 8, y + 5, GuiTheme.TEXT);
		GuiTheme.text(g, font, String.valueOf(SessionStats.blocksMined), x + w - 8 - font.width(String.valueOf(SessionStats.blocksMined)), y + 5, GuiTheme.ACCENT);

		if (config.oreMinerEnabled) {
			GuiTheme.text(g, font, OreMiner.modeLabel(), x + 8, y + 18, AutomationController.paused ? GuiTheme.WARN : GuiTheme.OK);
			String target = OreMiner.targetLabel();
			if (target.length() > 24) {
				target = target.substring(0, 23) + "…";
			}
			GuiTheme.muted(g, font, target, x + 8, y + 32);
		} else {
			GuiTheme.text(g, font, AutomationController.clickerStatus(), x + 8, y + 18, AutomationController.paused ? GuiTheme.WARN : GuiTheme.OK);
			GuiTheme.muted(g, font, "Aim at a block, it clicks", x + 8, y + 32);
		}
	}

	private static int fade(int argb, float pulse) {
		int a = (argb >>> 24) & 0xFF;
		int r = (argb >>> 16) & 0xFF;
		int g = (argb >>> 8) & 0xFF;
		int b = argb & 0xFF;
		a = Mth.clamp(Math.round(a * pulse), 80, 255);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
