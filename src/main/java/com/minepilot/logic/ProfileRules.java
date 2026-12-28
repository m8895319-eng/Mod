package com.minepilot.logic;

/**
 * Named presets for 2.5. Old "mining" maps to iron.
 */
public final class ProfileRules {
	private ProfileRules() {
	}

	public static String normalize(String raw) {
		if (raw == null || raw.isBlank()) {
			return "custom";
		}
		String v = raw.trim().toLowerCase().replace(' ', '_');
		return switch (v) {
			case "default" -> "default";
			case "diamonds", "diamond", "diamond_hunter" -> "diamonds";
			case "iron", "iron_mining", "mining" -> "iron";
			case "deep", "deep_mining" -> "deep";
			default -> "custom";
		};
	}

	public static boolean isPreset(String raw) {
		String key = normalize(raw);
		return !key.equals("custom");
	}
}
