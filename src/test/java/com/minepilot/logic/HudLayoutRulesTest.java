package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayoutRulesTest {
	@Test
	void sizesAndLines() {
		assertEquals(70, HudLayoutRules.scale(10));
		assertEquals(160, HudLayoutRules.scale(200));
		assertEquals(210, HudLayoutRules.baseWidth(2));
		assertEquals(150, HudLayoutRules.panelWidth(0, 100));
		assertTrue(HudLayoutRules.panelWidth(1, 150) > HudLayoutRules.panelWidth(1, 100));
		assertEquals(0, HudLayoutRules.coord(-4, 40));
		assertEquals(40, HudLayoutRules.coord(99, 40));
		int lines = HudLayoutRules.lineCount(1, true, true, true, true, true, 3);
		assertTrue(lines >= 10);
		assertTrue(HudLayoutRules.panelHeight(lines, 100) > 40);
	}
}
