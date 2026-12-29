package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XrayRulesTest {
	@Test
	void hidesTerrainKeepsOresAndChests() {
		assertTrue(XrayRules.hide("stone"));
		assertTrue(XrayRules.hide("deepslate"));
		assertTrue(XrayRules.hide("netherrack"));
		assertTrue(XrayRules.hide("dirt"));
		assertFalse(XrayRules.hide("diamond_ore"));
		assertFalse(XrayRules.hide("deepslate_iron_ore"));
		assertFalse(XrayRules.hide("ancient_debris"));
		assertFalse(XrayRules.hide("chest"));
		assertFalse(XrayRules.hide("spawner"));
		assertFalse(XrayRules.hide("lava"));
		assertFalse(XrayRules.hide("glass"));
	}
}
