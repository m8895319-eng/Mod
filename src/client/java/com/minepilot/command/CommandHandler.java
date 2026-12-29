package com.minepilot.command;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.engine.MineEngine;
import com.minepilot.gui.MinePilotScreen;
import com.minepilot.logic.CommandParser;
import com.minepilot.logic.MineMode;
import com.minepilot.logic.OreKind;
import com.minepilot.xray.Xray;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;

public final class CommandHandler {
	private static final Deque<String> HISTORY = new ArrayDeque<>();

	private CommandHandler() {
	}

	public static boolean handleChat(Minecraft mc, String message) {
		if (!CommandParser.isCommand(message)) {
			return false;
		}
		run(mc, message);
		return true;
	}

	public static String run(Minecraft mc, String raw) {
		CommandParser.Parsed parsed = CommandParser.parse(raw);
		pushHistory(raw);
		if (!parsed.ok()) {
			String msg = Component.translatable("minepilot.cmd.err." + parsed.error).getString();
			AutomationController.notifyRaw(mc, msg);
			return msg;
		}
		String reply = execute(mc, parsed);
		AutomationController.notifyRaw(mc, reply);
		return reply;
	}

	private static String execute(Minecraft mc, CommandParser.Parsed p) {
		return switch (p.name) {
			case "help" -> Component.translatable("minepilot.cmd.help").getString();
			case "status" -> status();
			case "stop", "cancel" -> {
				AutomationController.stopAll(mc);
				yield Component.translatable("minepilot.cmd.stopped").getString();
			}
			case "pause" -> {
				AutomationController.pauseFor(mc, "minepilot.notify.paused");
				yield Component.translatable("minepilot.notify.paused").getString();
			}
			case "resume" -> {
				AutomationController.paused = false;
				MineEngine.resume();
				yield Component.translatable("minepilot.notify.resumed").getString();
			}
			case "settings" -> {
				mc.gui.setScreen(new MinePilotScreen());
				yield Component.translatable("minepilot.cmd.settings").getString();
			}
			case "profile" -> {
				MinePilotConfig.INSTANCE.applyProfile(p.args[0]);
				yield Component.translatable("minepilot.cmd.profile", p.args[0]).getString();
			}
			case "goto" -> {
				int x = Integer.parseInt(p.args[0]);
				int y = Integer.parseInt(p.args[1]);
				int z = Integer.parseInt(p.args[2]);
				AutomationController.paused = false;
				MineEngine.resume();
				MineEngine.beginGoto(x, y, z);
				mc.gui.setScreen(null);
				yield Component.translatable("minepilot.cmd.goto", x, y, z).getString();
			}
			case "veinmine" -> {
				MinePilotConfig.INSTANCE.mineMode = MineMode.VEIN.name();
				MinePilotConfig.save();
				AutomationController.setMinerEnabled(mc, true);
				MineEngine.beginMine();
				mc.gui.setScreen(null);
				yield Component.translatable("minepilot.cmd.vein").getString();
			}
			case "mine" -> mine(mc, p.args[0]);
			case "xray" -> {
				boolean on = !MinePilotConfig.INSTANCE.xrayEnabled;
				Xray.setEnabled(mc, on);
				yield Component.translatable(on ? "minepilot.notify.xray.on" : "minepilot.notify.xray.off").getString();
			}
			default -> Component.translatable("minepilot.cmd.err.unknown").getString();
		};
	}

	private static String mine(Minecraft mc, String arg) {
		String ore = CommandParser.oreName(arg);
		MinePilotConfig c = MinePilotConfig.INSTANCE;
		if ("all".equalsIgnoreCase(arg) || ore == null && "all".equalsIgnoreCase(arg)) {
			for (OreKind k : OreKind.values()) {
				c.setOreEnabled(k, k != OreKind.OTHER);
			}
		} else if (ore != null) {
			for (OreKind k : OreKind.values()) {
				c.setOreEnabled(k, k.id.equals(ore));
			}
		}
		MinePilotConfig.save();
		AutomationController.setMinerEnabled(mc, true);
		MineEngine.beginMine();
		mc.gui.setScreen(null);
		return Component.translatable("minepilot.cmd.mine", arg).getString();
	}

	private static String status() {
		return Component.translatable(
			"minepilot.cmd.status",
			MineEngine.state().name(),
			MineEngine.command().isEmpty() ? "-" : MineEngine.command(),
			MineEngine.lastError().isEmpty() ? "-" : MineEngine.lastError()
		).getString();
	}

	private static void pushHistory(String line) {
		HISTORY.addFirst(line);
		while (HISTORY.size() > 16) {
			HISTORY.removeLast();
		}
	}

	public static String[] history() {
		return HISTORY.toArray(String[]::new);
	}

	public static void reset() {
		HISTORY.clear();
	}
}
