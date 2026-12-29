package com.minepilot.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses Baritone-style client commands. No Minecraft types.
 */
public final class CommandParser {
	private CommandParser() {
	}

	public static final class Parsed {
		public final String name;
		public final String[] args;
		public final String error;

		public Parsed(String name, String[] args, String error) {
			this.name = name;
			this.args = args == null ? new String[0] : args;
			this.error = error;
		}

		public boolean ok() {
			return error == null;
		}
	}

	public static Parsed parse(String raw) {
		if (raw == null) {
			return new Parsed("", new String[0], "empty");
		}
		String line = raw.trim();
		if (line.startsWith(".")) {
			line = line.substring(1).trim();
		}
		if (line.isEmpty()) {
			return new Parsed("", new String[0], "empty");
		}
		String[] parts = line.split("\\s+");
		String name = parts[0].toLowerCase(Locale.ROOT);
		String[] args = new String[parts.length - 1];
		System.arraycopy(parts, 1, args, 0, args.length);
		return switch (name) {
			case "goto" -> parseGoto(name, args);
			case "stop", "pause", "resume", "cancel", "status", "help", "settings", "veinmine", "xray", "tour", "wp", "waypoint" ->
				new Parsed(name, args, null);
			case "mine" -> parseMine(args);
			case "profile" -> args.length == 0
				? new Parsed(name, args, "profile_arg")
				: new Parsed(name, args, null);
			case "all" -> new Parsed("mine", new String[] {"all"}, null);
			default -> new Parsed(name, args, "unknown");
		};
	}

	private static Parsed parseGoto(String name, String[] args) {
		if (args.length == 0) {
			return new Parsed(name, args, "goto_args");
		}
		boolean allInts = true;
		for (String a : args) {
			if (!isInt(a)) {
				allInts = false;
				break;
			}
		}
		if (allInts && args.length != 3) {
			return new Parsed(name, args, "goto_args");
		}
		return new Parsed(name, args, null);
	}

	public static boolean coords(String[] args) {
		return args != null && args.length == 3 && isInt(args[0]) && isInt(args[1]) && isInt(args[2]);
	}

	public static String joinArgs(String[] args) {
		if (args == null || args.length == 0) {
			return "";
		}
		return String.join(" ", args);
	}

	private static Parsed parseMine(String[] args) {
		if (args.length == 0) {
			return new Parsed("mine", args, "mine_arg");
		}
		String ore = args[0].toLowerCase(Locale.ROOT);
		if (oreName(ore) == null && !"all".equals(ore)) {
			return new Parsed("mine", args, "mine_unknown");
		}
		return new Parsed("mine", args, null);
	}

	public static String oreName(String raw) {
		if (raw == null) {
			return null;
		}
		String v = raw.toLowerCase(Locale.ROOT).replace("minecraft:", "");
		return switch (v) {
			case "coal", "coal_ore", "deepslate_coal_ore" -> "coal";
			case "iron", "iron_ore", "deepslate_iron_ore" -> "iron";
			case "copper", "copper_ore", "deepslate_copper_ore" -> "copper";
			case "gold", "gold_ore", "deepslate_gold_ore", "nether_gold_ore" -> "gold";
			case "redstone", "redstone_ore", "deepslate_redstone_ore" -> "redstone";
			case "lapis", "lapis_ore", "deepslate_lapis_ore", "lapis_lazuli" -> "lapis";
			case "diamond", "diamond_ore", "deepslate_diamond_ore" -> "diamond";
			case "emerald", "emerald_ore", "deepslate_emerald_ore" -> "emerald";
			case "quartz", "nether_quartz_ore", "quartz_ore" -> "quartz";
			case "debris", "ancient_debris" -> "debris";
			case "other" -> "other";
			default -> null;
		};
	}

	public static List<String> suggest(String prefix) {
		String p = prefix == null ? "" : prefix.trim();
		if (p.startsWith(".")) {
			p = p.substring(1);
		}
		p = p.toLowerCase(Locale.ROOT);
		String[] cmds = {
			"goto", "stop", "pause", "resume", "cancel",
			"mine", "veinmine", "status", "help", "settings", "profile", "xray",
			"tour", "wp"
		};
		List<String> out = new ArrayList<>();
		for (String c : cmds) {
			if (c.startsWith(p)) {
				out.add("." + c);
			}
		}
		if (p.startsWith("mine ")) {
			String rest = p.substring(5);
			for (String o : new String[] {
				"all", "coal_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore",
				"lapis_ore", "diamond_ore", "emerald_ore", "quartz_ore", "ancient_debris"
			}) {
				if (o.startsWith(rest)) {
					out.add(".mine " + o);
				}
			}
		}
		return out;
	}

	public static boolean isCommand(String raw) {
		if (raw == null) {
			return false;
		}
		String t = raw.trim();
		return t.startsWith(".") && t.length() > 1;
	}

	private static boolean isInt(String s) {
		try {
			Integer.parseInt(s);
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}
}
