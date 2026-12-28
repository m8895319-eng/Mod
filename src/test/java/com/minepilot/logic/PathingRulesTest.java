package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathingRulesTest {
	@Test
	void refusesLavaVoidAndWalls() {
		assertTrue(PathingRules.canStep(false, false, false, false, false, false, false, false));
		assertFalse(PathingRules.canStep(true, false, false, false, false, false, false, false));
		assertFalse(PathingRules.canStep(false, false, false, false, false, true, false, false));
		assertFalse(PathingRules.canStep(false, false, false, false, true, false, false, false));
		assertFalse(PathingRules.canStep(false, false, false, false, false, false, true, false));
		assertFalse(PathingRules.canStep(false, true, true, false, false, false, false, false));
		assertFalse(PathingRules.canStep(false, true, false, true, false, false, false, false));
		assertFalse(PathingRules.canStep(false, true, false, false, false, false, false, true));
		assertTrue(PathingRules.canStep(false, true, false, false, false, false, false, false));
	}

	@Test
	void fillerNextToLavaIsSkipped() {
		assertTrue(PathingRules.avoidBreakFiller(false, true));
		assertFalse(PathingRules.avoidBreakFiller(true, true));
		assertFalse(PathingRules.avoidBreakFiller(false, false));
		assertTrue(PathingRules.stuck(90, 90));
		assertFalse(PathingRules.stuck(10, 90));
	}
}
