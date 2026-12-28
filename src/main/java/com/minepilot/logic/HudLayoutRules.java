package com.minepilot.logic;

/**
 * HUD placement, scale, and line counts.
 */
public final class HudLayoutRules {
	private HudLayoutRules() {
	}

	public static int scale(int value) {
		return ConfigRules.clamp(value, 70, 160);
	}

	public static int coord(int value, int max) {
		return ConfigRules.clamp(value, 0, Math.max(0, max));
	}

	public static int baseWidth(int style) {
		return switch (ConfigRules.hudStyle(style)) {
			case 2 -> 210;
			case 0 -> 150;
			default -> 188;
		};
	}

	public static int panelWidth(int style, int scalePercent) {
		return Math.max(80, baseWidth(style) * scale(scalePercent) / 100);
	}

	public static int panelHeight(int lines, int scalePercent) {
		int h = 10 + Math.max(1, lines) * 11;
		return Math.max(22, h * scale(scalePercent) / 100);
	}

	public static int lineCount(
		int style,
		boolean showTarget,
		boolean showTool,
		boolean showStats,
		boolean showQuota,
		boolean showEsp,
		int espLines
	) {
		int lines = 2;
		if (ConfigRules.hudStyle(style) != 0) {
			lines++;
		}
		if (showTarget) {
			lines++;
		}
		if (showTool) {
			lines++;
		}
		if (showStats) {
			lines++;
		}
		if (showQuota) {
			lines++;
		}
		if (showEsp) {
			lines += 1 + Math.max(0, espLines);
		}
		return lines;
	}
}
