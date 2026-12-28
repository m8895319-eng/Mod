package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigRulesTest {
	@Test
	void clampsAndParses() {
		assertEquals(12, ConfigRules.clamp(3, 12, 32));
		assertEquals(32, ConfigRules.clamp(99, 12, 32));
		assertEquals(BALANCED, SearchStrategy.parse("nope"));
		assertEquals(SearchStrategy.PRIORITY, SearchStrategy.parse("priority"));
		assertEquals(MineMode.VEIN, MineMode.parse(null));
		assertEquals("netherite", ConfigRules.normalizeMaterial("Netherite"));
		assertEquals("any", ConfigRules.normalizeMaterial("wood"));
		assertEquals("top_right", ConfigRules.normalizeHudCorner("tr"));
	}

	private static final SearchStrategy BALANCED = SearchStrategy.BALANCED;
}
