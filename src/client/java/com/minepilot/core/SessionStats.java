package com.minepilot.core;

import net.minecraft.core.BlockPos;

/**
 * In-memory session counters. Reset when leaving a world.
 */
public final class SessionStats {
	public static int blocksMined;
	public static BlockPos lastMined;
	public static String lastNotice = "";

	private SessionStats() {
	}

	public static void reset() {
		blocksMined = 0;
		lastMined = null;
		lastNotice = "";
	}

	public static void mined(BlockPos pos) {
		blocksMined++;
		lastMined = pos.immutable();
	}
}
