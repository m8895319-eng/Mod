package com.minepilot.core;

import com.minepilot.logic.OreKind;
import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;

/**
 * In-memory session counters. Reset when leaving a world.
 */
public final class SessionStats {
	public static int blocksMined;
	public static int quotaMined;
	public static BlockPos lastMined;
	public static String lastNotice = "";
	public static long startedAt;
	public static final Map<OreKind, Integer> byKind = new EnumMap<>(OreKind.class);
	private static final Deque<String> recent = new ArrayDeque<>();

	private SessionStats() {
	}

	public static void reset() {
		blocksMined = 0;
		quotaMined = 0;
		lastMined = null;
		lastNotice = "";
		startedAt = System.currentTimeMillis();
		byKind.clear();
		recent.clear();
	}

	public static void ensureClock() {
		if (startedAt == 0L) {
			startedAt = System.currentTimeMillis();
		}
	}

	public static void resetQuota() {
		quotaMined = 0;
	}

	public static void mined(BlockPos pos, OreKind kind) {
		blocksMined++;
		if (kind != null) {
			quotaMined++;
		}
		lastMined = pos.immutable();
		if (kind != null) {
			byKind.merge(kind, 1, Integer::sum);
			String name = net.minecraft.network.chat.Component.translatable(kind.translationKey()).getString();
			pushRecent(name + "  " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
		}
	}

	public static void mined(BlockPos pos) {
		mined(pos, null);
	}

	public static String runtimeLabel() {
		ensureClock();
		long sec = Math.max(0L, (System.currentTimeMillis() - startedAt) / 1000L);
		long m = sec / 60L;
		long s = sec % 60L;
		return net.minecraft.network.chat.Component.translatable("minepilot.time", m, s).getString();
	}

	public static int count(OreKind kind) {
		return byKind.getOrDefault(kind, 0);
	}

	public static String[] recentTargets() {
		return recent.toArray(String[]::new);
	}

	private static void pushRecent(String line) {
		recent.addFirst(line);
		while (recent.size() > 6) {
			recent.removeLast();
		}
	}
}
