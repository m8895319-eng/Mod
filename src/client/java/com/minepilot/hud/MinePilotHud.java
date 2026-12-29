package com.minepilot.hud;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.engine.MineEngine;
import com.minepilot.esp.OreEsp;
import com.minepilot.gui.GuiTheme;
import com.minepilot.gui.Texts;
import com.minepilot.logic.HudLayoutRules;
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

		boolean minerOn = config.oreMinerEnabled;
		boolean clickerOn = config.autoClickerEnabled;
		boolean espOn = config.espEnabled;
		boolean xrayOn = config.xrayEnabled;
		boolean active = minerOn || clickerOn || espOn || xrayOn || MineEngine.job() != MineEngine.Job.NONE;
		if (!active && !AutomationController.paused) {
			return;
		}

		OreEsp.Hit[] espHits = (espOn && config.hudShowEsp && config.espList) ? OreEsp.hits() : new OreEsp.Hit[0];
		int espLines = Math.min(6, espHits.length);
		boolean showQuota = config.quotaEnabled && minerOn;
		int lines = HudLayoutRules.lineCount(
			config.hudStyle,
			config.hudShowTarget,
			config.hudShowTool,
			config.hudShowStats,
			showQuota,
			espOn && config.hudShowEsp,
			espLines
		);

		Font font = mc.font;
		int w = HudLayoutRules.panelWidth(config.hudStyle, config.hudScale);
		int h = HudLayoutRules.panelHeight(lines, config.hudScale);
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		int pad = 8;
		int x;
		int y;
		if (config.hudCustom) {
			x = HudLayoutRules.coord(config.hudX, Math.max(0, sw - w));
			y = HudLayoutRules.coord(config.hudY, Math.max(0, sh - h));
		} else {
			switch (config.hudCorner) {
				case "top_right" -> {
					x = sw - w - pad;
					y = pad;
				}
				case "bottom_left" -> {
					x = pad;
					y = sh - h - pad;
				}
				case "bottom_right" -> {
					x = sw - w - pad;
					y = sh - h - pad;
				}
				default -> {
					x = pad;
					y = pad;
				}
			}
		}

		int panel = GuiTheme.withAlpha(0x10121C, config.hudOpacity);
		int bar = minerOn ? GuiTheme.ACCENT : (espOn ? 0xFF5EEAD4 : GuiTheme.OK);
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
		if (config.hudStyle != 0) {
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
		if (showQuota) {
			GuiTheme.muted(g, font, Texts.t("minepilot.hud.quota", SessionStats.quotaMined, config.quotaAmount), tx, ty);
			ty += 11;
		}
		if (espOn && config.hudShowEsp) {
			GuiTheme.text(g, font, Texts.t("minepilot.hud.esp", OreEsp.count()), tx, ty, 0xFF5EEAD4);
			ty += 11;
			if (config.espList) {
				int shown = 0;
				for (OreEsp.Hit hit : espHits) {
					if (shown >= 6) {
						break;
					}
					String name = config.espLabels
						? Texts.t(hit.kind.translationKey())
						: "#";
					String line = config.espDistance
						? Texts.t("minepilot.hud.esp_line", name, Texts.t("minepilot.hud.dist", Math.round(hit.dist * 10.0) / 10.0))
						: name;
					GuiTheme.muted(g, font, clip(font, line, w - 16), tx, ty);
					ty += 11;
					shown++;
				}
			}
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
