package com.minepilot.hud;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.gui.GuiTheme;
import com.minepilot.gui.Texts;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.toolmanager.ToolManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Компактный оверлей. Скрывается F1 и выключателем HUD.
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
		int style = config.hudStyle;
		int w = style == 2 ? 210 : style == 0 ? 150 : 188;
		int lines = 2;
		if (config.hudShowTarget) {
			lines++;
		}
		if (config.hudShowTool) {
			lines++;
		}
		if (config.hudShowStats) {
			lines++;
		}
		if (config.quotaEnabled) {
			lines++;
		}
		if (style != 0) {
			lines++;
		}
		int h = 10 + lines * 11;
		int x;
		int y;
		int pad = 8;
		switch (config.hudCorner) {
			case "top_right" -> {
				x = mc.getWindow().getGuiScaledWidth() - w - pad;
				y = pad;
			}
			case "bottom_left" -> {
				x = pad;
				y = mc.getWindow().getGuiScaledHeight() - h - pad;
			}
			case "bottom_right" -> {
				x = mc.getWindow().getGuiScaledWidth() - w - pad;
				y = mc.getWindow().getGuiScaledHeight() - h - pad;
			}
			default -> {
				x = pad;
				y = pad;
			}
		}

		int panel = GuiTheme.withAlpha(0x10121C, config.hudOpacity);
		int bar = config.oreMinerEnabled ? GuiTheme.ACCENT : GuiTheme.OK;
		GuiTheme.fill(g, x, y, w, h, panel);
		GuiTheme.fill(g, x, y, 2, h, bar);

		int tx = x + 8;
		int ty = y + 5;
		GuiTheme.text(g, font, Texts.t("minepilot.hud.title"), tx, ty, GuiTheme.ACCENT);
		ty += 11;
		String status = AutomationController.paused
			? Texts.t("minepilot.status.paused")
			: (active ? Texts.t("minepilot.status.active") : Texts.t("minepilot.status.idle"));
		int sc = AutomationController.paused ? GuiTheme.WARN : GuiTheme.OK;
		GuiTheme.text(g, font, Texts.t("minepilot.hud.status", status), tx, ty, sc);
		ty += 11;
		if (style != 0) {
			GuiTheme.muted(g, font, Texts.t("minepilot.hud.miner", AutomationController.minerStatus()), tx, ty);
			ty += 11;
		}
		if (config.hudShowTarget) {
			String target = OreMiner.typeLabel();
			double dist = OreMiner.targetDistance(mc.player);
			String line = dist > 0.05
				? Texts.t("minepilot.hud.target_dist", target, Texts.t("minepilot.hud.dist", Math.round(dist * 10.0) / 10.0))
				: Texts.t("minepilot.hud.target", OreMiner.targetLabel());
			GuiTheme.muted(g, font, clip(font, line, w - 16), tx, ty);
			ty += 11;
		}
		if (config.hudShowTool) {
			GuiTheme.muted(g, font, clip(font, Texts.t("minepilot.hud.tool", ToolManager.heldLabel(mc.player)), w - 16), tx, ty);
			ty += 11;
		}
		if (config.hudShowStats) {
			GuiTheme.muted(g, font, Texts.t("minepilot.hud.mined", SessionStats.blocksMined, SessionStats.runtimeLabel()), tx, ty);
			ty += 11;
		}
		if (config.quotaEnabled) {
			GuiTheme.muted(g, font, Texts.t("minepilot.hud.quota", SessionStats.quotaMined, config.quotaAmount), tx, ty);
		}
	}

	private static String clip(Font font, String line, int max) {
		if (font.width(line) <= max) {
			return line;
		}
		String cut = line;
		while (cut.length() > 3 && font.width(cut + "…") > max) {
			cut = cut.substring(0, cut.length() - 1);
		}
		return cut + "…";
	}
}
