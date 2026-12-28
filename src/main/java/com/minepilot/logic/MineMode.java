package com.minepilot.logic;

public enum MineMode {
	SINGLE,
	VEIN,
	CONTINUOUS;

	public static MineMode parse(String raw) {
		if (raw == null || raw.isBlank()) {
			return VEIN;
		}
		try {
			return valueOf(raw.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			return VEIN;
		}
	}
}
