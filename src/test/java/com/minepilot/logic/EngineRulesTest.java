package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineRulesTest {
	@Test
	void legalAndIllegalTransitions() {
		assertTrue(EngineRules.canTransition(EngineState.IDLE, EngineState.SEARCHING));
		assertTrue(EngineRules.canTransition(EngineState.PLANNING, EngineState.NAVIGATING));
		assertTrue(EngineRules.canTransition(EngineState.NAVIGATING, EngineState.REPLANNING));
		assertTrue(EngineRules.canTransition(EngineState.MINING, EngineState.COLLECTING));
		assertTrue(EngineRules.canTransition(EngineState.PAUSED, EngineState.NAVIGATING));
		assertTrue(EngineRules.canTransition(EngineState.REPLANNING, EngineState.NAVIGATING));
		assertTrue(EngineRules.canTransition(EngineState.MINING, EngineState.IDLE));
		assertTrue(EngineRules.canTransition(EngineState.ERROR, EngineState.SEARCHING));
		assertFalse(EngineRules.canTransition(EngineState.IDLE, EngineState.MINING));
		assertFalse(EngineRules.canTransition(EngineState.COMPLETED, EngineState.NAVIGATING));
		assertEquals(EngineState.IDLE, EngineRules.require(EngineState.IDLE, EngineState.MINING));
		assertEquals(EngineState.PLANNING, EngineRules.require(EngineState.SEARCHING, EngineState.PLANNING));
	}
}
