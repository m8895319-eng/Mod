package com.minepilot.logic;

public enum SearchStrategy {
	NEAREST,
	PRIORITY,
	VEIN,
	BALANCED,
	PATH_COST;

	public static SearchStrategy parse(String raw) {
		if (raw == null || raw.isBlank()) {
			return BALANCED;
		}
		try {
			return valueOf(raw.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			return BALANCED;
		}
	}
}
