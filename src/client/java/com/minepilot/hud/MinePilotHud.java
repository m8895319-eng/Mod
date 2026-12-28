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
		int w = 140;
		int h = 40;
		GuiTheme.fill(g, x, y, w, h, GuiTheme.PANEL);
		GuiTheme.fill(g, x, y, 2, h, config.oreMinerEnabled ? GuiTheme.WARN : GuiTheme.ACCENT);

		String mode = AutomationController.activeMode();
		GuiTheme.text(g, font, mode, x + 8, y + 5, GuiTheme.TEXT);
		String count = String.valueOf(SessionStats.blocksMined);
		GuiTheme.text(g, font, count, x + w - 8 - font.width(count), y + 5, GuiTheme.MUTED);

		String line = config.oreMinerEnabled ? OreMiner.targetLabel() : AutomationController.clickerStatus();
		if (line.length() > 22) {
			line = line.substring(0, 21) + "…";
		}
		GuiTheme.muted(g, font, line, x + 8, y + 22);
	}
}
