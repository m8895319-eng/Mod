package com.minepilot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minepilot.MinePilot;
import com.minepilot.oreminer.OreType;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent client settings stored in config/minepilot.json.
 */
public final class MinePilotConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minepilot.json");

	public static MinePilotConfig INSTANCE = new MinePilotConfig();

	public boolean autoClickerEnabled = false;
	public boolean autoClickerHold = true;
	public boolean autoClickerLeft = true;
	public int autoClickerCps = 8;
	public int autoClickerDelayTicks = 0;

	public boolean oreMinerEnabled = false;
	public int searchRadius = 24;
	public boolean stopWhenNoTargets = false;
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

	public boolean toolSwapEnabled = true;
	public int durabilityThreshold = 5;
	public boolean preferHighestDurability = true;
	public boolean matchToolToBlock = true;

	public boolean hudEnabled = true;
	public boolean animations = true;

	public boolean isOreEnabled(OreType type) {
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

	public void setOreEnabled(OreType type, boolean value) {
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
		};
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
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(INSTANCE, writer);
			}
		} catch (IOException e) {
			MinePilot.LOGGER.warn("Could not save config", e);
		}
	}

	public void sanitize() {
		autoClickerCps = clamp(autoClickerCps, 1, 20);
		autoClickerDelayTicks = clamp(autoClickerDelayTicks, 0, 40);
		searchRadius = clamp(searchRadius, 12, 32);
		durabilityThreshold = clamp(durabilityThreshold, 1, 50);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
