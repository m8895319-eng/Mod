package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRulesTest {
	@Test
	void classifiesTools() {
		assertTrue(ToolRules.isToolPath("diamond_pickaxe"));
		assertTrue(ToolRules.isToolPath("netherite_axe"));
		assertFalse(ToolRules.isToolPath("diamond"));
		assertEquals("pickaxe", ToolRules.family("iron_pickaxe"));
		assertEquals(5, ToolRules.materialRank("netherite_pickaxe"));
	}

	@Test
	void enchantedRejectedWhenDisabled() {
		double banned = ToolRules.score(8.0, 90, true, true, false, 4, 0);
		double plain = ToolRules.score(8.0, 90, true, false, false, 4, 0);
		assertTrue(plain > banned);
	}

	@Test
	void preferredMaterialGetsBonus() {
		double diamond = ToolRules.score(8.0, 50, true, false, true, 4, 4);
		double iron = ToolRules.score(8.0, 50, true, false, true, 3, 4);
		assertTrue(diamond > iron);
	}

	@Test
	void threshold() {
		assertTrue(ToolRules.belowThreshold(5, 5));
		assertFalse(ToolRules.belowThreshold(6, 5));
	}
}
