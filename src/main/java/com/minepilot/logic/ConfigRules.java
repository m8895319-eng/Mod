package com.minepilot.logic;

public final class ConfigRules {
	private ConfigRules() {
	}

	public static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public static String normalizeMaterial(String raw) {
		if (raw == null || raw.isBlank()) {
			return "any";
		}
		String v = raw.trim().toLowerCase();
		return switch (v) {
			case "netherite", "diamond", "iron", "stone", "any" -> v;
			default -> "any";
		};
	}

	public static String normalizeHudCorner(String raw) {
		if (raw == null) {
			return "top_left";
		}
		return switch (raw.trim().toLowerCase()) {
			case "top_right", "tr" -> "top_right";
			case "bottom_left", "bl" -> "bottom_left";
			case "bottom_right", "br" -> "bottom_right";
			default -> "top_left";
		};
	}

	public static int hudStyle(int style) {
		return clamp(style, 0, 2);
	}
}
