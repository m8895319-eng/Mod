package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileRulesTest {
	@Test
	void mapsNames() {
		assertEquals("default", ProfileRules.normalize("Default"));
		assertEquals("diamonds", ProfileRules.normalize("diamond_hunter"));
		assertEquals("iron", ProfileRules.normalize("mining"));
		assertEquals("iron", ProfileRules.normalize("iron_mining"));
		assertEquals("deep", ProfileRules.normalize("Deep Mining"));
		assertEquals("custom", ProfileRules.normalize("nope"));
		assertTrue(ProfileRules.isPreset("diamonds"));
		assertFalse(ProfileRules.isPreset("custom"));
	}
}
