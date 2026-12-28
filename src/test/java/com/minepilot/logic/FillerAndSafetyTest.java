package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FillerAndSafetyTest {
	@Test
	void stoneIsFillerChestIsNot() {
		assertTrue(FillerBlocks.isFiller("stone"));
		assertTrue(FillerBlocks.isFiller("deepslate"));
		assertFalse(FillerBlocks.isFiller("chest"));
		assertFalse(FillerBlocks.isFiller("diamond_ore"));
		assertFalse(FillerBlocks.isFiller("obsidian"));
		assertFalse(FillerBlocks.isFiller("spawner"));
	}

	@Test
	void hazardsAreDetected() {
		assertTrue(SafetyRules.isHazardPath("lava"));
		assertTrue(SafetyRules.isHazardPath("magma_block"));
		assertFalse(SafetyRules.isHazardPath("stone"));
		assertTrue(SafetyRules.isDrop(true, true, true));
		assertFalse(SafetyRules.isDrop(true, true, false));
	}
}
