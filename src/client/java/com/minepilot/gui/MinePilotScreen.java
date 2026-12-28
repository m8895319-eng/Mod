package com.minepilot.gui;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.input.ModKeyMappings;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.oreminer.OreType;
import com.minepilot.toolmanager.ToolManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom dark GUI. Widgets are immediate-mode hitboxes rebuilt each frame.
 */
public final class MinePilotScreen extends Screen {
	private enum Tab {
		DASHBOARD("Dashboard"),
		CLICKER("Clicker"),
		MINER("Ore Dig"),
		TOOLS("Tools"),
		SETTINGS("Settings");

		final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	private record Hit(String id, int x, int y, int w, int h, Runnable action) {
	}

	private Tab tab = Tab.DASHBOARD;
	private final List<Hit> hits = new ArrayList<>();
	private int px, py, pw, ph;

	public MinePilotScreen() {
		super(Component.literal("MinePilot"));
	}

	@Override
	protected void init() {
		pw = Math.min(460, width - 16);
		ph = Math.min(256, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		hits.clear();

		GuiTheme.fill(g, 0, 0, width, height, GuiTheme.OVERLAY);
		GuiTheme.panel(g, px, py, pw, ph);

		int navW = 108;
		GuiTheme.fill(g, px, py, navW, ph, GuiTheme.SIDEBAR);
		GuiTheme.fill(g, px + navW, py, 1, ph, GuiTheme.PANEL_EDGE);

		Font font = this.font;
		GuiTheme.text(g, font, "MINEPILOT", px + 14, py + 14, GuiTheme.ACCENT);
		GuiTheme.muted(g, font, "two exclusive modes", px + 14, py + 26);

		int navY = py + 46;
		for (Tab candidate : Tab.values()) {
			boolean selected = candidate == tab;
			boolean hover = GuiTheme.hovered(mouseX, mouseY, px + 8, navY, navW - 16, 20);
			if (selected) {
				GuiTheme.fill(g, px, navY, 3, 20, GuiTheme.ACCENT);
				GuiTheme.fill(g, px + 8, navY, navW - 16, 20, GuiTheme.INNER);
			} else if (hover) {
				GuiTheme.fill(g, px + 8, navY, navW - 16, 20, GuiTheme.INNER_HOVER);
			}
			GuiTheme.text(g, font, candidate.label, px + 16, navY + 6, selected ? GuiTheme.TEXT : GuiTheme.MUTED);
			int y = navY;
			hits.add(new Hit("tab-" + candidate.name(), px + 8, y, navW - 16, 20, () -> tab = candidate));
			navY += 24;
		}

		int cx = px + navW + 14;
		int cy = py + 14;
		int cw = pw - navW - 28;
		switch (tab) {
			case DASHBOARD -> drawDashboard(g, font, cx, cy, cw, mouseX, mouseY);
			case CLICKER -> drawClicker(g, font, cx, cy, cw, mouseX, mouseY);
			case MINER -> drawMiner(g, font, cx, cy, cw, mouseX, mouseY);
			case TOOLS -> drawTools(g, font, cx, cy, cw, mouseX, mouseY);
			case SETTINGS -> drawSettings(g, font, cx, cy, cw, mouseX, mouseY);
		}
	}

	private void drawDashboard(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		GuiTheme.text(g, font, "Dashboard", x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, "Live status for this world", x, y + 12);

		Minecraft mc = minecraft;
		String clicker = AutomationController.clickerStatus();
		String miner = AutomationController.minerStatus();
		String tool = ToolManager.heldLabel(mc == null ? null : mc.player);
		String target = OreMiner.targetLabel();

		int cardY = y + 32;
		int cardW = (w - 8) / 2;
		statCard(g, font, x, cardY, cardW, 44, "Clicker", clicker, GuiTheme.statusColor(clicker), mx, my);
		statCard(g, font, x + cardW + 8, cardY, cardW, 44, "Ore Dig", miner, GuiTheme.statusColor(miner), mx, my);
		statCard(g, font, x, cardY + 52, cardW, 44, "Mined this session", String.valueOf(SessionStats.blocksMined), GuiTheme.ACCENT, mx, my);
		statCard(g, font, x + cardW + 8, cardY + 52, cardW, 44, "Target", trim(target, 18), GuiTheme.WARN, mx, my);

		GuiTheme.muted(g, font, "Tool  " + trim(tool, 28), x, cardY + 108);
		if (!SessionStats.lastNotice.isEmpty()) {
			GuiTheme.text(g, font, trim(SessionStats.lastNotice, 42), x, cardY + 122, GuiTheme.MUTED);
		}

		toggleRow(g, font, x, py + ph - 34, w, "Pause automation", AutomationController.paused, mx, my, () -> {
			AutomationController.paused = !AutomationController.paused;
		});
	}

	private void drawClicker(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, "Auto Clicker", x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, "Clicks where you look. Does not walk.", x, y + 12);

		int row = y + 32;
		toggleRow(g, font, x, row, w, "Enable clicker  (turns Ore Dig off)", c.autoClickerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setClickerEnabled(mc, !c.autoClickerEnabled);
			}
		});
		row += 22;
		toggleRow(g, font, x, row, w, c.autoClickerHold ? "Mode: hold (continuous mine)" : "Mode: click (pulses)", c.autoClickerHold, mx, my, () -> {
			c.autoClickerHold = !c.autoClickerHold;
			MinePilotConfig.save();
		});
		row += 22;
		toggleRow(g, font, x, row, w, c.autoClickerLeft ? "Button: left  (mine / attack)" : "Button: right (use / place)", c.autoClickerLeft, mx, my, () -> {
			c.autoClickerLeft = !c.autoClickerLeft;
			MinePilotConfig.save();
		});
		row += 26;
		sliderRow(g, font, x, row, w, "Click speed", c.autoClickerCps + " CPS", c.autoClickerCps, 1, 20, mx, my, "cps", v -> {
			c.autoClickerCps = v;
			MinePilotConfig.save();
		});
		row += 26;
		sliderRow(g, font, x, row, w, "Extra delay", c.autoClickerDelayTicks + " ticks", c.autoClickerDelayTicks, 0, 20, mx, my, "delay", v -> {
			c.autoClickerDelayTicks = v;
			MinePilotConfig.save();
		});
		GuiTheme.muted(g, font, "Hotkey  " + ModKeyMappings.toggleClicker.getTranslatedKeyMessage().getString() + "   ·   you aim, it clicks", x, row + 28);
	}

	private void drawMiner(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, "Ore Dig", x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, "Mines only the selected ore, then picks up that ore's drops.", x, y + 12);

		int row = y + 30;
		toggleRow(g, font, x, row, w, "Enable ore dig  (turns Clicker off)", c.oreMinerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setMinerEnabled(mc, !c.oreMinerEnabled);
			}
		});
		row += 20;
		toggleRow(g, font, x, row, w, "Stop when no ores left", c.stopWhenNoTargets, mx, my, () -> {
			c.stopWhenNoTargets = !c.stopWhenNoTargets;
			MinePilotConfig.save();
		});
		row += 22;
		sliderRow(g, font, x, row, w, "Search radius", c.searchRadius + " blocks", c.searchRadius, 12, 32, mx, my, "radius", v -> {
			c.searchRadius = v;
			MinePilotConfig.save();
		});
		row += 22;

		GuiTheme.muted(g, font, "Ores", x, row);
		row += 11;
		int col = 0;
		int chipW = (w - 6) / 2;
		for (OreType type : OreType.values()) {
			int cx = x + col * (chipW + 6);
			int cy = row;
			boolean on = c.isOreEnabled(type);
			boolean hover = GuiTheme.hovered(mx, my, cx, cy, chipW, 14);
			String label = Component.translatable(type.translationKey()).getString();
			GuiTheme.chip(g, font, cx, cy, chipW, 14, label, on, hover, type.accent);
			hits.add(new Hit("ore-" + type.id, cx, cy, chipW, 14, () -> {
				c.setOreEnabled(type, !on);
				MinePilotConfig.save();
			}));
			col++;
			if (col == 2) {
				col = 0;
				row += 16;
			}
		}
	}

	private void drawTools(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, "Tool Manager", x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, "Swap before a tool breaks", x, y + 12);

		int row = y + 36;
		toggleRow(g, font, x, row, w, "Automatic replacement", c.toolSwapEnabled, mx, my, () -> {
			c.toolSwapEnabled = !c.toolSwapEnabled;
			MinePilotConfig.save();
		});
		row += 22;
		toggleRow(g, font, x, row, w, "Prefer highest remaining durability", c.preferHighestDurability, mx, my, () -> {
			c.preferHighestDurability = !c.preferHighestDurability;
			MinePilotConfig.save();
		});
		row += 22;
		toggleRow(g, font, x, row, w, "Match tool to the target block", c.matchToolToBlock, mx, my, () -> {
			c.matchToolToBlock = !c.matchToolToBlock;
			MinePilotConfig.save();
		});
		row += 28;
		sliderRow(g, font, x, row, w, "Durability floor", c.durabilityThreshold + "%", c.durabilityThreshold, 1, 40, mx, my, "durability", v -> {
			c.durabilityThreshold = v;
			MinePilotConfig.save();
		});
		row += 36;
		Minecraft mc = minecraft;
		GuiTheme.card(g, x, row, w, 40, false);
		GuiTheme.muted(g, font, "Current equipment", x + 8, row + 6);
		GuiTheme.text(g, font, trim(ToolManager.heldLabel(mc == null ? null : mc.player), 36), x + 8, row + 20, GuiTheme.TEXT);
	}

	private void drawSettings(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, "Settings", x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, "Keys can also be rebound in Controls", x, y + 12);

		int row = y + 36;
		toggleRow(g, font, x, row, w, "Show HUD", c.hudEnabled, mx, my, () -> {
			c.hudEnabled = !c.hudEnabled;
			MinePilotConfig.save();
		});
		row += 22;
		toggleRow(g, font, x, row, w, "Motion in the HUD", c.animations, mx, my, () -> {
			c.animations = !c.animations;
			MinePilotConfig.save();
		});
		row += 28;
		keyRow(g, font, x, row, w, "Menu", ModKeyMappings.openMenu);
		row += 16;
		keyRow(g, font, x, row, w, "Auto Clicker", ModKeyMappings.toggleClicker);
		row += 16;
		keyRow(g, font, x, row, w, "Ore Miner", ModKeyMappings.toggleMiner);
		row += 16;
		keyRow(g, font, x, row, w, "Pause", ModKeyMappings.pause);
		row += 16;
		keyRow(g, font, x, row, w, "HUD", ModKeyMappings.toggleHud);
		row += 28;
		GuiTheme.muted(g, font, "Config saved to config/minepilot.json", x, row);
	}

	private void statCard(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, String value, int color, int mx, int my) {
		boolean hover = GuiTheme.hovered(mx, my, x, y, w, h);
		GuiTheme.card(g, x, y, w, h, hover);
		GuiTheme.muted(g, font, label, x + 8, y + 8);
		GuiTheme.text(g, font, value, x + 8, y + 22, color);
	}

	private void toggleRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, boolean on, int mx, int my, Runnable action) {
		int h = 18;
		boolean hover = GuiTheme.hovered(mx, my, x, y, w, h);
		GuiTheme.text(g, font, label, x, y + 4, hover ? GuiTheme.TEXT : GuiTheme.MUTED);
		GuiTheme.toggle(g, x + w - 30, y + 1, on, hover);
		hits.add(new Hit("toggle-" + label, x, y, w, h, action));
	}

	private void sliderRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, String value, int current, int min, int max, int mx, int my, String id, java.util.function.IntConsumer setter) {
		GuiTheme.text(g, font, label, x, y, GuiTheme.MUTED);
		GuiTheme.text(g, font, value, x + w - font.width(value), y, GuiTheme.TEXT);
		int sx = x;
		int sy = y + 12;
		int sw = w;
		boolean hover = GuiTheme.hovered(mx, my, sx, sy, sw, 14);
		float t = (current - min) / (float) Math.max(1, max - min);
		GuiTheme.slider(g, sx, sy, sw, t, hover);
		hits.add(new Hit("slider-" + id, sx, sy, sw, 14, () -> {
			int next = Math.round(GuiTheme.sliderValue(mx, sx, sw, min, max));
			setter.accept(Math.max(min, Math.min(max, next)));
		}));
	}

	private void keyRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, net.minecraft.client.KeyMapping mapping) {
		GuiTheme.text(g, font, label, x, y, GuiTheme.MUTED);
		String key = mapping.getTranslatedKeyMessage().getString();
		GuiTheme.text(g, font, key, x + w - font.width(key), y, GuiTheme.ACCENT);
	}

	private static String trim(String value, int max) {
		if (value.length() <= max) {
			return value;
		}
		return value.substring(0, Math.max(0, max - 1)) + "…";
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit hit = hits.get(i);
			if (GuiTheme.hovered(mx, my, hit.x, hit.y, hit.w, hit.h)) {
				hit.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
