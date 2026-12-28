package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuotaRulesTest {
	@Test
	void stopsAtAmount() {
		assertFalse(QuotaRules.reached(true, 63, 64));
		assertTrue(QuotaRules.reached(true, 64, 64));
		assertTrue(QuotaRules.reached(true, 80, 64));
		assertFalse(QuotaRules.reached(false, 80, 64));
		assertFalse(QuotaRules.shouldStartNewTarget(true, 64, 64));
		assertTrue(QuotaRules.shouldStartNewTarget(true, 10, 64));
	}
}
