package com.minepilot.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Premium dark / violet control-center chrome.
 */
public final class GuiTheme {
	public static final int OVERLAY = 0xC0060710;
	public static final int PANEL = 0xF210121C;
	public static final int PANEL_EDGE = 0x338B7CFF;
	public static final int SIDEBAR = 0xF20B0D16;
	public static final int INNER = 0xFF181B26;
	public static final int INNER_HOVER = 0xFF222636;
	public static final int ACCENT = 0xFF8B7CFF;
	public static final int ACCENT_DIM = 0xFF5C52C8;
	public static final int TEXT = 0xFFECEEF6;
	public static final int MUTED = 0xFF8E93A6;
	public static final int OK = 0xFF6BCB8B;
	public static final int WARN = 0xFFE0B35A;
	public static final int DANGER = 0xFFE06A6A;
	public static final int TRACK = 0xFF2C3142;

	private GuiTheme() {
	}

	public static void fill(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + h, color);
	}

	public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		fill(g, x, y, w, 1, color);
		fill(g, x, y + h - 1, w, 1, color);
		fill(g, x, y, 1, h, color);
		fill(g, x + w - 1, y, 1, h, color);
	}

	public static void roundish(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		fill(g, x + 2, y, w - 4, h, color);
		fill(g, x, y + 2, w, h - 4, color);
		fill(g, x + 1, y + 1, w - 2, h - 2, color);
	}

	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		roundish(g, x, y, w, h, PANEL);
		outline(g, x + 1, y + 1, w - 2, h - 2, 0x228B7CFF);
		fill(g, x, y + 2, 3, h - 4, ACCENT_DIM);
	}

	public static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
		roundish(g, x, y, w, h, hover ? INNER_HOVER : INNER);
		outline(g, x, y, w, h, hover ? 0x558B7CFF : 0x22262C38);
	}

	public static void text(GuiGraphicsExtractor g, Font font, String value, int x, int y, int color) {
		g.text(font, Component.literal(value), x, y, color, false);
	}

	public static void text(GuiGraphicsExtractor g, Font font, Component value, int x, int y, int color) {
		g.text(font, value, x, y, color, false);
	}

	public static void muted(GuiGraphicsExtractor g, Font font, String value, int x, int y) {
		text(g, font, value, x, y, MUTED);
	}

	public static boolean hovered(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, boolean hover) {
		int w = 30;
		int h = 16;
		int bg = on ? ACCENT_DIM : TRACK;
		if (hover) {
			bg = on ? ACCENT : 0xFF4A5160;
		}
		roundish(g, x, y, w, h, bg);
		int knob = on ? x + w - 14 : x + 2;
		roundish(g, knob, y + 2, 12, h - 4, 0xFFF4F6F8);
	}

	public static void slider(GuiGraphicsExtractor g, int x, int y, int w, float t, boolean hover) {
		int trackY = y + 6;
		fill(g, x, trackY, w, 3, TRACK);
		int filled = Mth.clamp(Math.round(w * t), 0, w);
		fill(g, x, trackY, filled, 3, ACCENT_DIM);
		int knob = x + Mth.clamp(filled - 3, 0, w - 6);
		fill(g, knob, y + 2, 6, 11, hover ? 0xFFFFFFFF : ACCENT);
	}

	public static float sliderValue(double mx, int x, int w, int min, int max) {
		float t = (float) ((mx - x) / (double) w);
		t = Mth.clamp(t, 0.0F, 1.0F);
		return min + t * (max - min);
	}

	public static void chip(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean on, boolean hover, int accent) {
		int bg = on ? 0xFF1C1A2C : (hover ? INNER_HOVER : INNER);
		roundish(g, x, y, w, h, bg);
		outline(g, x, y, w, h, on ? accent : 0x18262C38);
		if (on) {
			fill(g, x, y + 2, 2, h - 4, accent);
		}
		int tx = x + 8;
		int ty = y + Math.max(1, (h - 8) / 2);
		text(g, font, label, tx, ty, on ? TEXT : MUTED);
	}

	public static void primaryButton(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean danger, boolean hover) {
		int bg = danger ? (hover ? 0xFFC45A5A : DANGER) : (hover ? ACCENT : ACCENT_DIM);
		roundish(g, x, y, w, h, bg);
		int tw = font.width(label);
		text(g, font, label, x + (w - tw) / 2, y + Math.max(2, (h - 8) / 2), 0xFFF7F7FF);
	}

	public static int statusColor(String status) {
		String value = status.toLowerCase();
		if (value.equals("off") || value.equals("idle")) {
			return MUTED;
		}
		if (value.contains("pause") || value.contains("search")) {
			return WARN;
		}
		if (value.contains("loot") || value.contains("mine") || value.contains("walk") || value.contains("hold")) {
			return OK;
		}
		return OK;
	}

	public static int withAlpha(int rgb, int alphaPercent) {
		int a = Mth.clamp(alphaPercent, 0, 100) * 255 / 100;
		return (a << 24) | (rgb & 0x00FFFFFF);
	}
}
