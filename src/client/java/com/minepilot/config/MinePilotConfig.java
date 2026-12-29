package com.minepilot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minepilot.MinePilot;
import com.minepilot.logic.ConfigRules;
import com.minepilot.logic.EspRules;
import com.minepilot.logic.HudLayoutRules;
import com.minepilot.logic.MineMode;
import com.minepilot.logic.OreKind;
import com.minepilot.logic.ProfileRules;
import com.minepilot.logic.SearchStrategy;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Persistent client settings stored in config/minepilot.json.
 */
public final class MinePilotConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir();
	private static final Path FILE = DIR.resolve("minepilot.json");

	public static MinePilotConfig INSTANCE = new MinePilotConfig();

	public boolean autoClickerEnabled = false;
	public boolean autoClickerHold = true;
	public boolean autoClickerLeft = true;
	public int autoClickerCps = 8;
	public int autoClickerDelayTicks = 0;

	public boolean oreMinerEnabled = false;
	public int searchRadius = 24;
	public int scanIntervalTicks = 12;
	public int maxSearchTicks = 200;
	public boolean stopWhenNoTargets = false;
	public boolean pauseOnFullInventory = true;
	public boolean quotaEnabled = true;
	public int quotaAmount = 64;
	public boolean selfCheck = true;
	public String searchStrategy = SearchStrategy.BALANCED.name();
	public String mineMode = MineMode.VEIN.name();
	public int pathMaxNodes = 4000;
	public int pathMaxMs = 40;
	public boolean pathSprint = true;

	public boolean xrayEnabled = false;

	public boolean espEnabled = false;
	public boolean espOutlines = true;
	public boolean espTracers = true;
	public boolean espDistance = true;
	public boolean espFinder = true;
	public boolean espLabels = true;
	public boolean espList = true;
	public int espRadius = 32;
	public int espOpacity = 75;
	public int espScanTicks = 6;
	public int espMaxHits = 96;
	public boolean espCoal = true;
	public boolean espIron = true;
	public boolean espCopper = true;
	public boolean espGold = true;
	public boolean espRedstone = true;
	public boolean espLapis = true;
	public boolean espDiamond = true;
	public boolean espEmerald = true;
	public boolean espQuartz = true;
	public boolean espDebris = true;
	public boolean espOther = false;

	public boolean oreCoal = true;
	public boolean oreIron = true;
	public boolean oreCopper = true;
	public boolean oreGold = true;
	public boolean oreRedstone = false;
	public boolean oreLapis = false;
	public boolean oreDiamond = true;
	public boolean oreEmerald = true;
	public boolean oreQuartz = false;
	public boolean oreDebris = true;
	public boolean oreOther = false;

	public int prioCoal = 2;
	public int prioIron = 3;
	public int prioCopper = 2;
	public int prioGold = 3;
	public int prioRedstone = 2;
	public int prioLapis = 2;
	public int prioDiamond = 5;
	public int prioEmerald = 4;
	public int prioQuartz = 2;
	public int prioDebris = 5;
	public int prioOther = 1;

	public boolean toolSwapEnabled = true;
	public int durabilityThreshold = 8;
	public boolean preferHighestDurability = true;
	public boolean matchToolToBlock = true;
	public boolean allowEnchantedTools = true;
	public boolean stopWhenNoTool = true;
	public String preferredMaterial = "any";

	public boolean hudEnabled = true;
	public boolean animations = true;
	public int hudStyle = 1;
	public int hudOpacity = 90;
	public int hudScale = 100;
	public String hudCorner = "top_left";
	public boolean hudCustom = false;
	public int hudX = 8;
	public int hudY = 8;
	public boolean hudShowTool = true;
	public boolean hudShowTarget = true;
	public boolean hudShowStats = true;
	public boolean hudShowEsp = true;

	public String activeProfile = "custom";

	public boolean isOreEnabled(OreKind type) {
		return switch (type) {
			case COAL -> oreCoal;
			case IRON -> oreIron;
			case COPPER -> oreCopper;
			case GOLD -> oreGold;
			case REDSTONE -> oreRedstone;
			case LAPIS -> oreLapis;
			case DIAMOND -> oreDiamond;
			case EMERALD -> oreEmerald;
			case QUARTZ -> oreQuartz;
			case DEBRIS -> oreDebris;
			case OTHER -> oreOther;
		};
	}

	public void setOreEnabled(OreKind type, boolean value) {
		switch (type) {
			case COAL -> oreCoal = value;
			case IRON -> oreIron = value;
			case COPPER -> oreCopper = value;
			case GOLD -> oreGold = value;
			case REDSTONE -> oreRedstone = value;
			case LAPIS -> oreLapis = value;
			case DIAMOND -> oreDiamond = value;
			case EMERALD -> oreEmerald = value;
			case QUARTZ -> oreQuartz = value;
			case DEBRIS -> oreDebris = value;
			case OTHER -> oreOther = value;
		}
	}

	public int getPriority(OreKind type) {
		return switch (type) {
			case COAL -> prioCoal;
			case IRON -> prioIron;
			case COPPER -> prioCopper;
			case GOLD -> prioGold;
			case REDSTONE -> prioRedstone;
			case LAPIS -> prioLapis;
			case DIAMOND -> prioDiamond;
			case EMERALD -> prioEmerald;
			case QUARTZ -> prioQuartz;
			case DEBRIS -> prioDebris;
			case OTHER -> prioOther;
		};
	}

	public void setPriority(OreKind type, int value) {
		int v = ConfigRules.clamp(value, 1, 5);
		switch (type) {
			case COAL -> prioCoal = v;
			case IRON -> prioIron = v;
			case COPPER -> prioCopper = v;
			case GOLD -> prioGold = v;
			case REDSTONE -> prioRedstone = v;
			case LAPIS -> prioLapis = v;
			case DIAMOND -> prioDiamond = v;
			case EMERALD -> prioEmerald = v;
			case QUARTZ -> prioQuartz = v;
			case DEBRIS -> prioDebris = v;
			case OTHER -> prioOther = v;
		}
	}

	public boolean isEspOreEnabled(OreKind type) {
		return switch (type) {
			case COAL -> espCoal;
			case IRON -> espIron;
			case COPPER -> espCopper;
			case GOLD -> espGold;
			case REDSTONE -> espRedstone;
			case LAPIS -> espLapis;
			case DIAMOND -> espDiamond;
			case EMERALD -> espEmerald;
			case QUARTZ -> espQuartz;
			case DEBRIS -> espDebris;
			case OTHER -> espOther;
		};
	}

	public void setEspOreEnabled(OreKind type, boolean value) {
		switch (type) {
			case COAL -> espCoal = value;
			case IRON -> espIron = value;
			case COPPER -> espCopper = value;
			case GOLD -> espGold = value;
			case REDSTONE -> espRedstone = value;
			case LAPIS -> espLapis = value;
			case DIAMOND -> espDiamond = value;
			case EMERALD -> espEmerald = value;
			case QUARTZ -> espQuartz = value;
			case DEBRIS -> espDebris = value;
			case OTHER -> espOther = value;
		}
	}

	public void setAllEspOres(boolean coal, boolean iron, boolean copper, boolean gold, boolean redstone,
		boolean lapis, boolean diamond, boolean emerald, boolean quartz, boolean debris, boolean other) {
		espCoal = coal;
		espIron = iron;
		espCopper = copper;
		espGold = gold;
		espRedstone = redstone;
		espLapis = lapis;
		espDiamond = diamond;
		espEmerald = emerald;
		espQuartz = quartz;
		espDebris = debris;
		espOther = other;
	}

	public SearchStrategy strategy() {
		return SearchStrategy.parse(searchStrategy);
	}

	public MineMode mode() {
		return MineMode.parse(mineMode);
	}

	public void applyProfile(String name) {
		String key = ProfileRules.normalize(name);
		MinePilotConfig fresh = new MinePilotConfig();
		switch (key) {
			case "default" -> {
				INSTANCE = fresh;
				INSTANCE.activeProfile = "default";
			}
			case "diamonds" -> {
				INSTANCE = fresh;
				disableCommonOres(INSTANCE);
				INSTANCE.oreDiamond = true;
				INSTANCE.oreEmerald = true;
				INSTANCE.oreDebris = true;
				INSTANCE.prioDiamond = 5;
				INSTANCE.prioEmerald = 4;
				INSTANCE.prioDebris = 5;
				INSTANCE.searchStrategy = SearchStrategy.PRIORITY.name();
				INSTANCE.mineMode = MineMode.VEIN.name();
				INSTANCE.searchRadius = 32;
				INSTANCE.espEnabled = true;
				INSTANCE.setAllEspOres(false, false, false, false, false, false, true, true, false, true, false);
				INSTANCE.activeProfile = "diamonds";
			}
			case "iron" -> {
				INSTANCE = fresh;
				disableCommonOres(INSTANCE);
				INSTANCE.oreCoal = true;
				INSTANCE.oreIron = true;
				INSTANCE.oreCopper = true;
				INSTANCE.searchStrategy = SearchStrategy.NEAREST.name();
				INSTANCE.mineMode = MineMode.CONTINUOUS.name();
				INSTANCE.searchRadius = 24;
				INSTANCE.espEnabled = true;
				INSTANCE.setAllEspOres(true, true, true, false, false, false, false, false, false, false, false);
				INSTANCE.activeProfile = "iron";
			}
			case "deep" -> {
				INSTANCE = fresh;
				disableCommonOres(INSTANCE);
				INSTANCE.oreGold = true;
				INSTANCE.oreRedstone = true;
				INSTANCE.oreLapis = true;
				INSTANCE.oreDiamond = true;
				INSTANCE.oreEmerald = true;
				INSTANCE.oreDebris = true;
				INSTANCE.prioDiamond = 5;
				INSTANCE.prioDebris = 5;
				INSTANCE.searchStrategy = SearchStrategy.PRIORITY.name();
				INSTANCE.mineMode = MineMode.VEIN.name();
				INSTANCE.searchRadius = 32;
				INSTANCE.espEnabled = true;
				INSTANCE.espRadius = 48;
				INSTANCE.setAllEspOres(false, false, false, true, true, true, true, true, false, true, false);
				INSTANCE.activeProfile = "deep";
			}
			default -> INSTANCE.activeProfile = "custom";
		}
		save();
	}

	private static void disableCommonOres(MinePilotConfig c) {
		c.oreCoal = false;
		c.oreIron = false;
		c.oreCopper = false;
		c.oreGold = false;
		c.oreRedstone = false;
		c.oreLapis = false;
		c.oreDiamond = false;
		c.oreEmerald = false;
		c.oreQuartz = false;
		c.oreDebris = false;
		c.oreOther = false;
	}

	public static void load() {
		if (!Files.isRegularFile(FILE)) {
			INSTANCE = new MinePilotConfig();
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			MinePilotConfig loaded = GSON.fromJson(reader, MinePilotConfig.class);
			INSTANCE = loaded != null ? loaded : new MinePilotConfig();
			INSTANCE.sanitize();
		} catch (Exception e) {
			MinePilot.LOGGER.warn("Could not read config, using defaults", e);
			INSTANCE = new MinePilotConfig();
		}
	}

	public static void save() {
		INSTANCE.sanitize();
		try {
			Files.createDirectories(FILE.getParent());
			Path tmp = FILE.resolveSibling("minepilot.json.tmp");
			try (Writer writer = Files.newBufferedWriter(tmp)) {
				GSON.toJson(INSTANCE, writer);
			}
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			try {
				Files.createDirectories(FILE.getParent());
				try (Writer writer = Files.newBufferedWriter(FILE)) {
					GSON.toJson(INSTANCE, writer);
				}
			} catch (IOException e2) {
				MinePilot.LOGGER.warn("Could not save config", e2);
			}
		}
	}

	public static String exportProfile(String name) {
		save();
		String safe = (name == null || name.isBlank()) ? "custom" : name.replaceAll("[^a-zA-Z0-9_-]", "_");
		Path out = DIR.resolve("minepilot-profile-" + safe + ".json");
		try {
			Files.copy(FILE, out, StandardCopyOption.REPLACE_EXISTING);
			return out.getFileName().toString();
		} catch (IOException e) {
			MinePilot.LOGGER.warn("Could not export profile", e);
			return null;
		}
	}

	public static boolean importProfile(String fileName) {
		Path in = DIR.resolve(fileName);
		if (!Files.isRegularFile(in)) {
			in = DIR.resolve("minepilot-profile-" + fileName + ".json");
		}
		if (!Files.isRegularFile(in)) {
			return false;
		}
		try (Reader reader = Files.newBufferedReader(in)) {
			MinePilotConfig loaded = GSON.fromJson(reader, MinePilotConfig.class);
			if (loaded == null) {
				return false;
			}
			INSTANCE = loaded;
			INSTANCE.sanitize();
			save();
			return true;
		} catch (Exception e) {
			MinePilot.LOGGER.warn("Could not import profile", e);
			return false;
		}
	}

	public void sanitize() {
		autoClickerCps = ConfigRules.clamp(autoClickerCps, 1, 20);
		autoClickerDelayTicks = ConfigRules.clamp(autoClickerDelayTicks, 0, 40);
		searchRadius = ConfigRules.clamp(searchRadius, 8, 32);
		scanIntervalTicks = ConfigRules.clamp(scanIntervalTicks, 4, 40);
		maxSearchTicks = ConfigRules.clamp(maxSearchTicks, 40, 400);
		quotaAmount = ConfigRules.clamp(quotaAmount, 1, 256);
		durabilityThreshold = ConfigRules.clamp(durabilityThreshold, 1, 50);
		hudOpacity = ConfigRules.clamp(hudOpacity, 40, 100);
		hudStyle = ConfigRules.hudStyle(hudStyle);
		hudScale = HudLayoutRules.scale(hudScale);
		hudX = HudLayoutRules.coord(hudX, 2000);
		hudY = HudLayoutRules.coord(hudY, 2000);
		preferredMaterial = ConfigRules.normalizeMaterial(preferredMaterial);
		hudCorner = ConfigRules.normalizeHudCorner(hudCorner);
		searchStrategy = strategy().name();
		mineMode = mode().name();
		pathMaxNodes = ConfigRules.clamp(pathMaxNodes, 500, 8000);
		pathMaxMs = ConfigRules.clamp(pathMaxMs, 5, 80);
		activeProfile = ProfileRules.normalize(activeProfile);
		espRadius = EspRules.radius(espRadius);
		espOpacity = EspRules.opacity(espOpacity);
		espScanTicks = EspRules.scanTicks(espScanTicks);
		espMaxHits = EspRules.maxHits(espMaxHits);
		for (OreKind kind : OreKind.values()) {
			setPriority(kind, getPriority(kind));
		}
	}
}
