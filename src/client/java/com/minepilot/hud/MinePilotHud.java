package com.minepilot.hud;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.gui.GuiTheme;
import com.minepilot.oreminer.OreMiner;
import net.minecraft.Util;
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
		if (!config.hudEnabled || mc.player == null || mc.options.hideGui) {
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
		int w = 138;
		int h = 46;

		float pulse = 1.0F;
		if (config.animations && active && !AutomationController.paused) {
			pulse = 0.75F + 0.25F * Mth.sin(Util.getMillis() / 420.0F);
		}
		int bg = GuiTheme.PANEL;
		GuiTheme.fill(g, x, y, w, h, bg);
		GuiTheme.fill(g, x, y, 2, h, fade(GuiTheme.ACCENT, pulse));

		String clicker = AutomationController.paused ? "PAUSED" : (config.autoClickerEnabled ? "CLK" : "clk");
		String miner = AutomationController.paused ? "PAUSED" : (config.oreMinerEnabled ? "ORE" : "ore");
		GuiTheme.text(g, font, "MinePilot", x + 8, y + 5, GuiTheme.TEXT);
		GuiTheme.text(g, font, clicker, x + 8, y + 18, config.autoClickerEnabled && !AutomationController.paused ? GuiTheme.OK : GuiTheme.MUTED);
		GuiTheme.text(g, font, miner, x + 48, y + 18, config.oreMinerEnabled && !AutomationController.paused ? GuiTheme.OK : GuiTheme.MUTED);
		GuiTheme.text(g, font, String.valueOf(SessionStats.blocksMined), x + w - 8 - font.width(String.valueOf(SessionStats.blocksMined)), y + 18, GuiTheme.ACCENT);

		String target = OreMiner.currentTarget() == null ? "No target" : OreMiner.targetLabel();
		if (target.length() > 22) {
			target = target.substring(0, 21) + "…";
		}
		GuiTheme.muted(g, font, target, x + 8, y + 32);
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
