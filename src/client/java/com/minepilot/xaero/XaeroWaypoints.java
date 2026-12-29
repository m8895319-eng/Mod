package com.minepilot.xaero;

import com.minepilot.logic.XaeroWaypoint;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Reads Xaero Minimap waypoint text files. No Xaero classes, no teleport.
 */
public final class XaeroWaypoints {
	private static final long MAX_FILE = 4L * 1024 * 1024;
	private static final int MAX_HITS = 512;

	private XaeroWaypoints() {
	}

	public static boolean filesPresent() {
		Path game = FabricLoader.getInstance().getGameDir();
		return Files.isDirectory(game.resolve("xaero").resolve("minimap"))
			|| Files.isDirectory(game.resolve("XaeroWaypoints"));
	}

	public static List<XaeroWaypoint> load(Minecraft mc, boolean includeDeath, boolean includeDisabled) {
		List<XaeroWaypoint> out = new ArrayList<>();
		Path game = FabricLoader.getInstance().getGameDir();
		String dim = dimensionHint(mc);
		scanRoot(game.resolve("xaero").resolve("minimap"), dim, includeDeath, includeDisabled, out);
		scanRoot(game.resolve("XaeroWaypoints"), dim, includeDeath, includeDisabled, out);
		return out;
	}

	public static String dimensionHint(Minecraft mc) {
		if (mc == null || mc.level == null) {
			return "";
		}
		return String.valueOf(mc.level.dimension()).toLowerCase(Locale.ROOT);
	}

	private static void scanRoot(Path root, String dim, boolean includeDeath, boolean includeDisabled, List<XaeroWaypoint> out) {
		if (!Files.isDirectory(root) || out.size() >= MAX_HITS) {
			return;
		}
		try (Stream<Path> walk = Files.walk(root, 6)) {
			walk.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt"))
				.filter(Files::isRegularFile)
				.forEach(p -> readFile(p, dim, includeDeath, includeDisabled, out));
		} catch (IOException ignored) {
		}
	}

	private static void readFile(Path file, String dim, boolean includeDeath, boolean includeDisabled, List<XaeroWaypoint> out) {
		if (out.size() >= MAX_HITS) {
			return;
		}
		try {
			if (Files.size(file) > MAX_FILE) {
				return;
			}
		} catch (IOException e) {
			return;
		}
		String folderDim = dimFromPath(file);
		if (!folderDim.isEmpty() && !dim.isEmpty() && !XaeroWaypoint.sameDimension(folderDim, dim)) {
			return;
		}
		List<String> lines;
		try {
			lines = Files.readAllLines(file, StandardCharsets.UTF_8);
		} catch (IOException e) {
			return;
		}
		for (String line : lines) {
			if (out.size() >= MAX_HITS) {
				return;
			}
			XaeroWaypoint w = XaeroWaypoint.parseLine(line, folderDim.isEmpty() ? dim : folderDim);
			if (w != null && w.usable(includeDeath, includeDisabled)) {
				out.add(w);
			}
		}
	}

	private static String dimFromPath(Path file) {
		Path p = file.getParent();
		while (p != null) {
			String name = p.getFileName() == null ? "" : p.getFileName().toString();
			if (name.startsWith("dim%")) {
				return name;
			}
			p = p.getParent();
		}
		return "";
	}
}
