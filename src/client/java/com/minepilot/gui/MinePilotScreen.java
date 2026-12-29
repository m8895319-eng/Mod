package com.minepilot.gui;

import com.minepilot.command.CommandHandler;
import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.core.SessionStats;
import com.minepilot.engine.MineEngine;
import com.minepilot.esp.OreEsp;
import com.minepilot.input.ModKeyMappings;
import com.minepilot.logic.CommandParser;
import com.minepilot.logic.MineMode;
import com.minepilot.logic.OreKind;
import com.minepilot.logic.SearchStrategy;
import com.minepilot.logic.XaeroWaypoint;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.toolmanager.ToolManager;
import com.minepilot.xaero.XaeroWaypoints;
import com.minepilot.xray.Xray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * MinePilot 3.0 control center. Immediate-mode hitboxes rebuilt each frame.
 */
public final class MinePilotScreen extends Screen {
	private enum Tab {
		DASHBOARD,
		UTILITIES,
		WAYPOINTS,
		ESP,
		MINER,
		CLICKER,
		TOOLS,
		HUD,
		SETTINGS;

		String label() {
			return Texts.t("minepilot.tab." + name());
		}
	}

	private record Hit(String id, int x, int y, int w, int h, Runnable action) {
	}

	private Tab tab = Tab.DASHBOARD;
	private final List<Hit> hits = new ArrayList<>();
	private String dragging;
	private IntConsumer dragSetter;
	private int dragMin, dragMax, dragX, dragW;
	private int px, py, pw, ph;

	public MinePilotScreen() {
		super(Component.translatable("minepilot.hud.title"));
	}

	@Override
	protected void init() {
		pw = Math.min(620, Math.max(460, width - 16));
		ph = Math.min(392, Math.max(300, height - 12));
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

		int navW = 128;
		GuiTheme.fill(g, px, py, navW, ph, GuiTheme.SIDEBAR);
		GuiTheme.fill(g, px + navW, py, 1, ph, 0x338B7CFF);

		Font font = this.font;
		GuiTheme.text(g, font, Texts.t("minepilot.ui.brand"), px + 14, py + 12, GuiTheme.ACCENT);
		GuiTheme.muted(g, font, Texts.t("minepilot.ui.edition"), px + 14, py + 24);

		int navY = py + 40;
		for (Tab candidate : Tab.values()) {
			boolean selected = candidate == tab;
			boolean hover = GuiTheme.hovered(mouseX, mouseY, px + 8, navY, navW - 16, 20);
			if (selected) {
				GuiTheme.fill(g, px, navY, 3, 20, GuiTheme.ACCENT);
				GuiTheme.roundish(g, px + 8, navY, navW - 16, 20, GuiTheme.INNER);
			} else if (hover) {
				GuiTheme.roundish(g, px + 8, navY, navW - 16, 20, GuiTheme.INNER_HOVER);
			}
			GuiTheme.text(g, font, candidate.label(), px + 16, navY + 6, selected ? GuiTheme.TEXT : GuiTheme.MUTED);
			int y = navY;
			hits.add(new Hit("tab-" + candidate.name(), px + 8, y, navW - 16, 20, () -> tab = candidate));
			navY += 22;
		}

		boolean running = AutomationController.anyEnabled() && !AutomationController.paused;
		int by = py + ph - 34;
		GuiTheme.primaryButton(g, font, px + 10, by, navW - 20, 22, running ? Texts.t("minepilot.ui.stop") : Texts.t("minepilot.ui.start"), running, GuiTheme.hovered(mouseX, mouseY, px + 10, by, navW - 20, 22));
		hits.add(new Hit("master", px + 10, by, navW - 20, 22, () -> {
			Minecraft mc = minecraft;
			if (mc == null) {
				return;
			}
			if (running) {
				AutomationController.stopAll(mc);
			} else {
				AutomationController.startAll(mc);
			}
		}));

		int cx = px + navW + 14;
		int cy = py + 12;
		int cw = pw - navW - 28;
		switch (tab) {
			case DASHBOARD -> drawDashboard(g, font, cx, cy, cw, mouseX, mouseY);
			case UTILITIES -> drawUtilities(g, font, cx, cy, cw, mouseX, mouseY);
			case WAYPOINTS -> drawWaypoints(g, font, cx, cy, cw, mouseX, mouseY);
			case ESP -> drawEsp(g, font, cx, cy, cw, mouseX, mouseY);
			case MINER -> drawMiner(g, font, cx, cy, cw, mouseX, mouseY);
			case TOOLS -> drawTools(g, font, cx, cy, cw, mouseX, mouseY);
			case CLICKER -> drawClicker(g, font, cx, cy, cw, mouseX, mouseY);
			case HUD -> drawHudEditor(g, font, cx, cy, cw, mouseX, mouseY);
			case SETTINGS -> drawSettings(g, font, cx, cy, cw, mouseX, mouseY);
		}
	}

	private void drawDashboard(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		GuiTheme.text(g, font, Texts.t("minepilot.dash.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.dash.subtitle", SessionStats.runtimeLabel()), x, y + 12);

		Minecraft mc = minecraft;
		String clicker = AutomationController.clickerStatus();
		String miner = AutomationController.minerStatus();
		String esp = AutomationController.espStatus();
		String tool = ToolManager.heldLabel(mc == null ? null : mc.player);
		String target = OreMiner.targetLabel();

		int cardY = y + 30;
		int cardW = (w - 8) / 2;
		statCard(g, font, x, cardY, cardW, 42, Texts.t("minepilot.dash.miner"), miner, GuiTheme.statusColor(miner), mx, my);
		statCard(g, font, x + cardW + 8, cardY, cardW, 42, Texts.t("minepilot.dash.clicker"), clicker, GuiTheme.statusColor(clicker), mx, my);
		statCard(g, font, x, cardY + 50, cardW, 42, Texts.t("minepilot.dash.esp"), esp, MinePilotConfig.INSTANCE.espEnabled ? GuiTheme.OK : GuiTheme.MUTED, mx, my);
		statCard(g, font, x + cardW + 8, cardY + 50, cardW, 42, Texts.t("minepilot.dash.target"), trim(target, 18), GuiTheme.WARN, mx, my);

		GuiTheme.muted(g, font, Texts.t("minepilot.dash.mined") + "  " + SessionStats.blocksMined, x, cardY + 100);
		GuiTheme.muted(g, font, Texts.t("minepilot.dash.tool", trim(tool, 32)), x, cardY + 112);
		GuiTheme.muted(g, font, Texts.t("minepilot.dash.spare", trim(ToolManager.spareLabel(mc == null ? null : mc.player), 30)), x, cardY + 124);
		if (!SessionStats.lastNotice.isEmpty()) {
			GuiTheme.text(g, font, trim(SessionStats.lastNotice, 48), x, cardY + 140, GuiTheme.MUTED);
		}

		int ry = cardY + 158;
		GuiTheme.muted(g, font, Texts.t("minepilot.dash.recent"), x, ry);
		ry += 12;
		for (String line : SessionStats.recentTargets()) {
			GuiTheme.text(g, font, trim(line, 42), x, ry, GuiTheme.TEXT);
			ry += 11;
		}

		ry += 8;
		GuiTheme.muted(g, font, Texts.t("minepilot.cmd.title") + "  ·  " + Texts.t("minepilot.engine." + MineEngine.state().name()), x, ry);
		ry += 14;
		String[] quick = {".help", ".status", ".pause", ".resume", ".stop", ".veinmine"};
		int qx = x;
		for (String cmd : quick) {
			int cw = Math.max(52, font.width(cmd) + 12);
			boolean hover = GuiTheme.hovered(mx, my, qx, ry, cw, 14);
			GuiTheme.chip(g, font, qx, ry, cw, 14, cmd, false, hover, GuiTheme.ACCENT);
			String run = cmd;
			hits.add(new Hit("cmd-" + cmd, qx, ry, cw, 14, () -> {
				if (minecraft != null) {
					CommandHandler.run(minecraft, run);
				}
			}));
			qx += cw + 6;
		}
		ry += 18;
		GuiTheme.muted(g, font, Texts.t("minepilot.cmd.hint"), x, ry);
		ry += 12;
		int shown = 0;
		for (String line : CommandHandler.history()) {
			if (shown >= 3) {
				break;
			}
			boolean hover = GuiTheme.hovered(mx, my, x, ry, w, 11);
			GuiTheme.text(g, font, trim(line, 46), x, ry, hover ? GuiTheme.ACCENT : GuiTheme.TEXT);
			String replay = line;
			hits.add(new Hit("hist-" + shown, x, ry, w, 11, () -> {
				if (minecraft != null) {
					CommandHandler.run(minecraft, replay);
				}
			}));
			ry += 11;
			shown++;
		}
		if (shown == 0) {
			for (String s : CommandParser.suggest(".")) {
				GuiTheme.muted(g, font, s, x, ry);
				ry += 11;
			}
		}
	}

	private void drawUtilities(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.util.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.util.hint"), x, y + 12);

		int row = y + 32;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.enable"), c.espEnabled, mx, my, () -> {
			c.espEnabled = !c.espEnabled;
			if (!c.espEnabled) {
				OreEsp.reset();
			}
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.xray.enable"), c.xrayEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				Xray.setEnabled(mc, !c.xrayEnabled);
			}
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.finder"), c.espFinder, mx, my, () -> {
			c.espFinder = !c.espFinder;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.enable"), c.oreMinerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setMinerEnabled(mc, !c.oreMinerEnabled);
			}
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.clicker.enable"), c.autoClickerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setClickerEnabled(mc, !c.autoClickerEnabled);
			}
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.auto"), c.toolSwapEnabled, mx, my, () -> {
			c.toolSwapEnabled = !c.toolSwapEnabled;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.settings.hud"), c.hudEnabled, mx, my, () -> {
			c.hudEnabled = !c.hudEnabled;
			MinePilotConfig.save();
		});
		row += 24;
		GuiTheme.card(g, x, row, w, 86, false);
		GuiTheme.muted(g, font, Texts.t("minepilot.util.safety"), x + 8, row + 8);
		GuiTheme.text(g, font, Texts.t("minepilot.util.solo"), x + 8, row + 22, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.util.nopacket"), x + 8, row + 36);
		GuiTheme.muted(g, font, Texts.t("minepilot.util.known"), x + 8, row + 50);
		GuiTheme.muted(g, font, Texts.t("minepilot.util.path"), x + 8, row + 64);
		row += 98;
		GuiTheme.muted(g, font, Texts.t("minepilot.esp.found", OreEsp.count()), x, row);
		OreEsp.Hit nearest = OreEsp.nearest();
		if (nearest != null) {
			String name = Texts.t(nearest.kind.translationKey());
			GuiTheme.text(g, font, Texts.t("minepilot.util.nearest", name, Texts.t("minepilot.hud.dist", Math.round(nearest.dist * 10.0) / 10.0)), x, row + 14, GuiTheme.ACCENT);
		}
	}

	private void drawWaypoints(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		Minecraft mc = minecraft;
		List<XaeroWaypoint> all = XaeroWaypoints.load(mc, false, false);
		GuiTheme.text(g, font, Texts.t("minepilot.wp.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.wp.subtitle", all.size()), x, y + 12);

		int row = y + 30;
		GuiTheme.chip(g, font, x, row, 120, 16, Texts.t("minepilot.wp.tour"), false, GuiTheme.hovered(mx, my, x, row, 120, 16), GuiTheme.ACCENT);
		hits.add(new Hit("wp-tour", x, row, 120, 16, () -> {
			if (mc != null) {
				CommandHandler.run(mc, ".tour");
			}
		}));
		GuiTheme.chip(g, font, x + 128, row, 90, 16, Texts.t("minepilot.wp.refresh"), false, GuiTheme.hovered(mx, my, x + 128, row, 90, 16), GuiTheme.OK);
		hits.add(new Hit("wp-refresh", x + 128, row, 90, 16, () -> {
		}));
		row += 22;
		if (all.isEmpty()) {
			GuiTheme.muted(g, font, Texts.t(XaeroWaypoints.filesPresent() ? "minepilot.wp.empty" : "minepilot.wp.missing"), x, row);
			return;
		}
		int px = (mc != null && mc.player != null) ? mc.player.blockPosition().getX() : 0;
		int py = (mc != null && mc.player != null) ? mc.player.blockPosition().getY() : 64;
		int pz = (mc != null && mc.player != null) ? mc.player.blockPosition().getZ() : 0;
		int shown = 0;
		for (XaeroWaypoint wp : all) {
			if (shown >= 12) {
				break;
			}
			double dist = Math.sqrt(wp.distSq(px, py, pz));
			String line = wp.name + "  " + Texts.t("minepilot.hud.dist", Math.round(dist));
			boolean hover = GuiTheme.hovered(mx, my, x, row, w, 16);
			GuiTheme.text(g, font, trim(line, 42), x, row + 3, hover ? GuiTheme.ACCENT : GuiTheme.TEXT);
			XaeroWaypoint chosen = wp;
			hits.add(new Hit("wp-" + shown, x, row, w, 16, () -> {
				if (mc != null) {
					CommandHandler.run(mc, ".goto " + chosen.name);
				}
			}));
			row += 16;
			shown++;
		}
	}

	private void drawEsp(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.esp.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.esp.subtitle", OreEsp.count()), x, y + 12);

		int row = y + 28;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.enable"), c.espEnabled, mx, my, () -> {
			c.espEnabled = !c.espEnabled;
			if (!c.espEnabled) {
				OreEsp.reset();
			}
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.xray.enable"), c.xrayEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				Xray.setEnabled(mc, !c.xrayEnabled);
			}
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.outlines"), c.espOutlines, mx, my, () -> {
			c.espOutlines = !c.espOutlines;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.tracers"), c.espTracers, mx, my, () -> {
			c.espTracers = !c.espTracers;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.distance"), c.espDistance, mx, my, () -> {
			c.espDistance = !c.espDistance;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.finder"), c.espFinder, mx, my, () -> {
			c.espFinder = !c.espFinder;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.labels"), c.espLabels, mx, my, () -> {
			c.espLabels = !c.espLabels;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.esp.list"), c.espList, mx, my, () -> {
			c.espList = !c.espList;
			MinePilotConfig.save();
		});
		row += 18;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.esp.radius"), Texts.t("minepilot.miner.radius_val", c.espRadius), c.espRadius, 8, 64, mx, my, "espr", v -> {
			c.espRadius = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.esp.opacity"), c.espOpacity + "%", c.espOpacity, 20, 100, mx, my, "espo", v -> {
			c.espOpacity = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.esp.scan"), Texts.t("minepilot.miner.scan_val", c.espScanTicks), c.espScanTicks, 2, 40, mx, my, "esps", v -> {
			c.espScanTicks = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.esp.max"), String.valueOf(c.espMaxHits), c.espMaxHits, 16, 200, mx, my, "espm", v -> {
			c.espMaxHits = v;
			MinePilotConfig.save();
		});
		row += 20;
		GuiTheme.muted(g, font, Texts.t("minepilot.esp.ores"), x, row);
		row += 12;
		int col = 0;
		int chipW = (w - 6) / 2;
		for (OreKind type : OreKind.values()) {
			int cx = x + col * (chipW + 6);
			boolean on = c.isEspOreEnabled(type);
			boolean hover = GuiTheme.hovered(mx, my, cx, row, chipW, 14);
			String label = Component.translatable(type.translationKey()).getString();
			GuiTheme.chip(g, font, cx, row, chipW, 14, label, on, hover, type.accent);
			hits.add(new Hit("espore-" + type.id, cx, row, chipW, 14, () -> {
				c.setEspOreEnabled(type, !on);
				MinePilotConfig.save();
			}));
			col++;
			if (col == 2) {
				col = 0;
				row += 16;
			}
		}
		if (col == 1) {
			row += 16;
		}
		row += 4;
		GuiTheme.muted(g, font, Texts.t("minepilot.esp.known"), x, row);
	}

	private void drawMiner(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.miner.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, OreMiner.modeLabel() + "  ·  " + trim(OreMiner.targetLabel(), 28), x, y + 12);

		int row = y + 28;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.enable"), c.oreMinerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setMinerEnabled(mc, !c.oreMinerEnabled);
			}
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.fullinv"), c.pauseOnFullInventory, mx, my, () -> {
			c.pauseOnFullInventory = !c.pauseOnFullInventory;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.stopempty"), c.stopWhenNoTargets, mx, my, () -> {
			c.stopWhenNoTargets = !c.stopWhenNoTargets;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.selfcheck"), c.selfCheck, mx, my, () -> {
			c.selfCheck = !c.selfCheck;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.quota"), c.quotaEnabled, mx, my, () -> {
			c.quotaEnabled = !c.quotaEnabled;
			MinePilotConfig.save();
		});
		row += 18;
		if (c.quotaEnabled) {
			sliderRow(g, font, x, row, w, Texts.t("minepilot.miner.quota_amount"),
				Texts.t("minepilot.miner.quota_val", SessionStats.quotaMined, c.quotaAmount),
				c.quotaAmount, 1, 256, mx, my, "quota", v -> {
					c.quotaAmount = v;
					MinePilotConfig.save();
				});
			row += 20;
		}

		GuiTheme.muted(g, font, Texts.t("minepilot.miner.search"), x, row);
		row += 12;
		row = chipRow(g, font, x, row, w, mx, my, "minepilot.strategy.", SearchStrategy.values(), c.strategy(), v -> {
			c.searchStrategy = v.name();
			MinePilotConfig.save();
		});
		row += 4;
		GuiTheme.muted(g, font, Texts.t("minepilot.miner.minemode"), x, row);
		row += 12;
		row = chipRow(g, font, x, row, w, mx, my, "minepilot.mode.", MineMode.values(), c.mode(), v -> {
			c.mineMode = v.name();
			MinePilotConfig.save();
		});
		row += 6;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.miner.radius"), Texts.t("minepilot.miner.radius_val", c.searchRadius), c.searchRadius, 8, 32, mx, my, "radius", v -> {
			c.searchRadius = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.miner.scan"), Texts.t("minepilot.miner.scan_val", c.scanIntervalTicks), c.scanIntervalTicks, 4, 40, mx, my, "scan", v -> {
			c.scanIntervalTicks = v;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.miner.sprint"), c.pathSprint, mx, my, () -> {
			c.pathSprint = !c.pathSprint;
			MinePilotConfig.save();
		});
		row += 16;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.miner.path_nodes"), String.valueOf(c.pathMaxNodes), c.pathMaxNodes, 500, 8000, mx, my, "pnodes", v -> {
			c.pathMaxNodes = v;
			MinePilotConfig.save();
		});
		row += 16;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.miner.path_ms"), Texts.t("minepilot.miner.path_ms_val", c.pathMaxMs), c.pathMaxMs, 5, 80, mx, my, "pms", v -> {
			c.pathMaxMs = v;
			MinePilotConfig.save();
		});
		row += 18;

		GuiTheme.muted(g, font, Texts.t("minepilot.miner.ores"), x, row);
		row += 12;
		int col = 0;
		int chipW = (w - 6) / 2;
		for (OreKind type : OreKind.values()) {
			int cx = x + col * (chipW + 6);
			boolean on = c.isOreEnabled(type);
			boolean hover = GuiTheme.hovered(mx, my, cx, row, chipW - 36, 14);
			String label = Component.translatable(type.translationKey()).getString();
			GuiTheme.chip(g, font, cx, row, chipW - 36, 14, label, on, hover, type.accent);
			hits.add(new Hit("ore-" + type.id, cx, row, chipW - 36, 14, () -> {
				c.setOreEnabled(type, !on);
				MinePilotConfig.save();
			}));
			int p = c.getPriority(type);
			GuiTheme.text(g, font, String.valueOf(p), cx + chipW - 28, row + 3, GuiTheme.ACCENT);
			hits.add(new Hit("prio-" + type.id, cx + chipW - 34, row, 28, 14, () -> {
				c.setPriority(type, p >= 5 ? 1 : p + 1);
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
		Minecraft mc = minecraft;
		GuiTheme.text(g, font, Texts.t("minepilot.tools.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.tools.hint"), x, y + 12);

		int row = y + 32;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.auto"), c.toolSwapEnabled, mx, my, () -> {
			c.toolSwapEnabled = !c.toolSwapEnabled;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.durability"), c.preferHighestDurability, mx, my, () -> {
			c.preferHighestDurability = !c.preferHighestDurability;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.match"), c.matchToolToBlock, mx, my, () -> {
			c.matchToolToBlock = !c.matchToolToBlock;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.enchants"), c.allowEnchantedTools, mx, my, () -> {
			c.allowEnchantedTools = !c.allowEnchantedTools;
			MinePilotConfig.save();
		});
		row += 18;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.tools.stop"), c.stopWhenNoTool, mx, my, () -> {
			c.stopWhenNoTool = !c.stopWhenNoTool;
			MinePilotConfig.save();
		});
		row += 22;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.tools.floor"), c.durabilityThreshold + "%", c.durabilityThreshold, 1, 40, mx, my, "durability", v -> {
			c.durabilityThreshold = v;
			MinePilotConfig.save();
		});
		row += 28;
		GuiTheme.muted(g, font, Texts.t("minepilot.tools.material"), x, row);
		row += 12;
		String[] mats = {"any", "netherite", "diamond", "iron", "stone"};
		int mx0 = x;
		for (String mat : mats) {
			boolean on = mat.equals(c.preferredMaterial);
			int cw = 70;
			GuiTheme.chip(g, font, mx0, row, cw, 14, Texts.t("minepilot.mat." + mat), on, GuiTheme.hovered(mx, my, mx0, row, cw, 14), GuiTheme.ACCENT);
			String pick = mat;
			hits.add(new Hit("mat-" + mat, mx0, row, cw, 14, () -> {
				c.preferredMaterial = pick;
				MinePilotConfig.save();
			}));
			mx0 += cw + 6;
		}
		row += 28;
		GuiTheme.card(g, x, row, w, 52, false);
		GuiTheme.muted(g, font, Texts.t("minepilot.tools.held"), x + 8, row + 8);
		GuiTheme.text(g, font, trim(ToolManager.heldLabel(mc == null ? null : mc.player), 40), x + 8, row + 20, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.tools.spare", trim(ToolManager.spareLabel(mc == null ? null : mc.player), 32)), x + 8, row + 34);
	}

	private void drawClicker(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.clicker.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.clicker.hint"), x, y + 12);

		int row = y + 32;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.clicker.enable"), c.autoClickerEnabled, mx, my, () -> {
			Minecraft mc = minecraft;
			if (mc != null) {
				AutomationController.setClickerEnabled(mc, !c.autoClickerEnabled);
			}
		});
		row += 20;
		toggleRow(g, font, x, row, w, c.autoClickerHold ? Texts.t("minepilot.clicker.hold") : Texts.t("minepilot.clicker.pulse"), c.autoClickerHold, mx, my, () -> {
			c.autoClickerHold = !c.autoClickerHold;
			MinePilotConfig.save();
		});
		row += 20;
		toggleRow(g, font, x, row, w, c.autoClickerLeft ? Texts.t("minepilot.clicker.left") : Texts.t("minepilot.clicker.right"), c.autoClickerLeft, mx, my, () -> {
			c.autoClickerLeft = !c.autoClickerLeft;
			MinePilotConfig.save();
		});
		row += 24;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.clicker.speed"), c.autoClickerCps + " К/с", c.autoClickerCps, 1, 20, mx, my, "cps", v -> {
			c.autoClickerCps = v;
			MinePilotConfig.save();
		});
		row += 24;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.clicker.delay"), Texts.t("minepilot.clicker.delay_val", c.autoClickerDelayTicks), c.autoClickerDelayTicks, 0, 20, mx, my, "delay", v -> {
			c.autoClickerDelayTicks = v;
			MinePilotConfig.save();
		});
		row += 28;
		GuiTheme.muted(g, font, Texts.t("minepilot.clicker.hotkey", ModKeyMappings.toggleClicker.getTranslatedKeyMessage().getString()), x, row);
		GuiTheme.muted(g, font, Texts.t("minepilot.clicker.note"), x, row + 12);
	}

	private void drawHudEditor(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.hudedit.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.hudedit.hint"), x, y + 12);

		int row = y + 30;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.settings.hud"), c.hudEnabled, mx, my, () -> {
			c.hudEnabled = !c.hudEnabled;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.settings.hud_tool"), c.hudShowTool, mx, my, () -> {
			c.hudShowTool = !c.hudShowTool;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.settings.hud_target"), c.hudShowTarget, mx, my, () -> {
			c.hudShowTarget = !c.hudShowTarget;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.settings.hud_stats"), c.hudShowStats, mx, my, () -> {
			c.hudShowStats = !c.hudShowStats;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.hudedit.esp"), c.hudShowEsp, mx, my, () -> {
			c.hudShowEsp = !c.hudShowEsp;
			MinePilotConfig.save();
		});
		row += 16;
		toggleRow(g, font, x, row, w, Texts.t("minepilot.hudedit.custom"), c.hudCustom, mx, my, () -> {
			c.hudCustom = !c.hudCustom;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.settings.opacity"), c.hudOpacity + "%", c.hudOpacity, 40, 100, mx, my, "hudop", v -> {
			c.hudOpacity = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.hudedit.scale"), c.hudScale + "%", c.hudScale, 70, 160, mx, my, "hudsc", v -> {
			c.hudScale = v;
			MinePilotConfig.save();
		});
		row += 20;
		sliderRow(g, font, x, row, w, Texts.t("minepilot.settings.style"), Texts.t("minepilot.hudstyle." + c.hudStyle), c.hudStyle, 0, 2, mx, my, "hudst", v -> {
			c.hudStyle = v;
			MinePilotConfig.save();
		});
		row += 20;
		if (c.hudCustom) {
			sliderRow(g, font, x, row, w, Texts.t("minepilot.hudedit.x"), String.valueOf(c.hudX), c.hudX, 0, 400, mx, my, "hudx", v -> {
				c.hudX = v;
				c.hudCustom = true;
				MinePilotConfig.save();
			});
			row += 20;
			sliderRow(g, font, x, row, w, Texts.t("minepilot.hudedit.y"), String.valueOf(c.hudY), c.hudY, 0, 400, mx, my, "hudy", v -> {
				c.hudY = v;
				c.hudCustom = true;
				MinePilotConfig.save();
			});
			row += 22;
		} else {
			GuiTheme.muted(g, font, Texts.t("minepilot.settings.corner"), x, row);
			row += 12;
			String[] corners = {"top_left", "top_right", "bottom_left", "bottom_right"};
			int cx = x;
			for (String corner : corners) {
				boolean on = corner.equals(c.hudCorner);
				int cw = (w - 18) / 4;
				GuiTheme.chip(g, font, cx, row, cw, 14, Texts.t("minepilot.corner." + corner), on, GuiTheme.hovered(mx, my, cx, row, cw, 14), GuiTheme.ACCENT);
				String pick = corner;
				hits.add(new Hit("corner-" + corner, cx, row, cw, 14, () -> {
					c.hudCorner = pick;
					c.hudCustom = false;
					MinePilotConfig.save();
				}));
				cx += cw + 6;
			}
			row += 22;
		}
		GuiTheme.card(g, x, row, w, 40, false);
		GuiTheme.muted(g, font, Texts.t("minepilot.hudedit.preview"), x + 8, row + 8);
		GuiTheme.text(g, font, Texts.t("minepilot.hud.title"), x + 8, row + 22, GuiTheme.ACCENT);
	}

	private void drawSettings(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my) {
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		GuiTheme.text(g, font, Texts.t("minepilot.settings.title"), x, y, GuiTheme.TEXT);
		GuiTheme.muted(g, font, Texts.t("minepilot.settings.hint", c.activeProfile), x, y + 12);

		int row = y + 30;
		GuiTheme.muted(g, font, Texts.t("minepilot.settings.profiles"), x, row);
		row += 12;
		profileChip(g, font, x, row, 90, mx, my, Texts.t("minepilot.profile.default"), "default");
		profileChip(g, font, x + 96, row, 110, mx, my, Texts.t("minepilot.profile.diamonds"), "diamonds");
		row += 20;
		profileChip(g, font, x, row, 110, mx, my, Texts.t("minepilot.profile.iron"), "iron");
		profileChip(g, font, x + 116, row, 110, mx, my, Texts.t("minepilot.profile.deep"), "deep");
		row += 22;
		GuiTheme.chip(g, font, x, row, 110, 16, Texts.t("minepilot.settings.save_custom"), false, GuiTheme.hovered(mx, my, x, row, 110, 16), GuiTheme.OK);
		hits.add(new Hit("save-custom", x, row, 110, 16, () -> {
			c.activeProfile = "custom";
			String name = MinePilotConfig.exportProfile("custom");
			SessionStats.lastNotice = name == null ? Texts.t("minepilot.settings.export_fail") : Texts.t("minepilot.settings.exported", name);
		}));
		GuiTheme.chip(g, font, x + 118, row, 110, 16, Texts.t("minepilot.settings.load_custom"), false, GuiTheme.hovered(mx, my, x + 118, row, 110, 16), GuiTheme.ACCENT);
		hits.add(new Hit("load-custom", x + 118, row, 110, 16, () -> {
			boolean ok = MinePilotConfig.importProfile("custom");
			SessionStats.lastNotice = ok ? Texts.t("minepilot.settings.loaded") : Texts.t("minepilot.settings.load_fail");
		}));
		row += 20;
		GuiTheme.chip(g, font, x, row, 90, 16, Texts.t("minepilot.settings.export"), false, GuiTheme.hovered(mx, my, x, row, 90, 16), GuiTheme.OK);
		hits.add(new Hit("export", x, row, 90, 16, () -> {
			String name = MinePilotConfig.exportProfile(c.activeProfile);
			SessionStats.lastNotice = name == null ? Texts.t("minepilot.settings.export_fail") : Texts.t("minepilot.settings.exported", name);
		}));
		GuiTheme.chip(g, font, x + 100, row, 90, 16, Texts.t("minepilot.settings.reset"), false, GuiTheme.hovered(mx, my, x + 100, row, 90, 16), GuiTheme.DANGER);
		hits.add(new Hit("reset", x + 100, row, 90, 16, () -> MinePilotConfig.INSTANCE.applyProfile("default")));
		row += 26;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_menu"), ModKeyMappings.openMenu);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_clicker"), ModKeyMappings.toggleClicker);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_miner"), ModKeyMappings.toggleMiner);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_esp"), ModKeyMappings.toggleEsp);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_pause"), ModKeyMappings.pause);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_hud"), ModKeyMappings.toggleHud);
		row += 12;
		keyRow(g, font, x, row, w, Texts.t("minepilot.settings.key_xray"), ModKeyMappings.toggleXray);
	}

	private void profileChip(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, String label, String id) {
		boolean on = id.equals(MinePilotConfig.INSTANCE.activeProfile);
		GuiTheme.chip(g, font, x, y, w, 16, label, on, GuiTheme.hovered(mx, my, x, y, w, 16), GuiTheme.ACCENT);
		hits.add(new Hit("profile-" + id, x, y, w, 16, () -> MinePilotConfig.INSTANCE.applyProfile(id)));
	}

	private <E extends Enum<E>> int chipRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, int mx, int my, String keyPrefix, E[] values, E current, java.util.function.Consumer<E> pick) {
		int n = values.length;
		int cw = Math.max(56, (w - (n - 1) * 6) / n);
		int cx = x;
		for (E value : values) {
			boolean on = value == current;
			String label = Texts.t(keyPrefix + value.name());
			GuiTheme.chip(g, font, cx, y, cw, 14, label, on, GuiTheme.hovered(mx, my, cx, y, cw, 14), GuiTheme.ACCENT);
			E chosen = value;
			hits.add(new Hit("enum-" + value.name(), cx, y, cw, 14, () -> pick.accept(chosen)));
			cx += cw + 6;
		}
		return y + 16;
	}

	private void statCard(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, String value, int color, int mx, int my) {
		boolean hover = GuiTheme.hovered(mx, my, x, y, w, h);
		GuiTheme.card(g, x, y, w, h, hover);
		GuiTheme.muted(g, font, label, x + 8, y + 7);
		GuiTheme.text(g, font, value, x + 8, y + 21, color);
	}

	private void toggleRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, boolean on, int mx, int my, Runnable action) {
		int h = 16;
		boolean hover = GuiTheme.hovered(mx, my, x, y, w, h);
		GuiTheme.text(g, font, label, x, y + 4, hover ? GuiTheme.TEXT : GuiTheme.MUTED);
		GuiTheme.toggle(g, x + w - 30, y, on, hover);
		hits.add(new Hit("toggle-" + label, x, y, w, h, action));
	}

	private void sliderRow(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, String value, int current, int min, int max, int mx, int my, String id, IntConsumer setter) {
		GuiTheme.text(g, font, label, x, y, GuiTheme.MUTED);
		GuiTheme.text(g, font, value, x + w - font.width(value), y, GuiTheme.TEXT);
		int sx = x;
		int sy = y + 11;
		int sw = w;
		boolean hover = GuiTheme.hovered(mx, my, sx, sy, sw, 12);
		float t = (current - min) / (float) Math.max(1, max - min);
		GuiTheme.slider(g, sx, sy, sw, t, hover);
		hits.add(new Hit("slider-" + id, sx, sy, sw, 12, () -> applySlider(mx, sx, sw, min, max, setter)));
		registerSlider(id, sx, sw, min, max, setter);
	}

	private void registerSlider(String id, int x, int w, int min, int max, IntConsumer setter) {
		if (dragging != null && dragging.equals(id)) {
			dragX = x;
			dragW = w;
			dragMin = min;
			dragMax = max;
			dragSetter = setter;
		}
	}

	private void applySlider(double mx, int x, int w, int min, int max, IntConsumer setter) {
		int next = Math.round(GuiTheme.sliderValue(mx, x, w, min, max));
		setter.accept(Math.max(min, Math.min(max, next)));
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
				if (hit.id.startsWith("slider-")) {
					dragging = hit.id.substring("slider-".length());
				}
				hit.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		dragSetter = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null && dragSetter != null) {
			applySlider(event.x(), dragX, dragW, dragMin, dragMax, dragSetter);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}
}
