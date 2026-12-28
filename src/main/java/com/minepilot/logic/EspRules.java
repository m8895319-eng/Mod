package com.minepilot.logic;

/**
 * Pure ESP scan/render limits. No Minecraft types so tests run on the JVM.
 */
public final class EspRules {
	private EspRules() {
	}

	public static int radius(int value) {
		return ConfigRules.clamp(value, 8, 64);
	}

	public static int opacity(int value) {
		return ConfigRules.clamp(value, 20, 100);
	}

	public static int scanTicks(int value) {
		return ConfigRules.clamp(value, 2, 40);
	}

	public static int maxHits(int value) {
		return ConfigRules.clamp(value, 16, 200);
	}

	public static boolean shouldScan(int tickAge, int interval) {
		int step = scanTicks(interval);
		return tickAge <= 1 || tickAge % step == 0;
	}

	public static boolean inChebyshev(int dx, int dy, int dz, int radius) {
		int r = radius(radius);
		return Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz)) <= r;
	}

	public static boolean include(boolean enabled, boolean kindEnabled, boolean clientKnown) {
		return enabled && kindEnabled && clientKnown;
	}

	public static float alpha(int opacityPercent) {
		return opacity(opacityPercent) / 100.0F;
	}

	public static float[] rgb(int accent) {
		return new float[] {
			((accent >> 16) & 0xFF) / 255.0F,
			((accent >> 8) & 0xFF) / 255.0F,
			(accent & 0xFF) / 255.0F
		};
	}

	public static int keepNearest(int found, int max) {
		return Math.min(Math.max(0, found), maxHits(max));
	}
}
