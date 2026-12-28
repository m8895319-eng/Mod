package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WatchdogRulesTest {
	@Test
	void tripsOnStallReplanAndPlanTime() {
		assertFalse(WatchdogRules.stalled(10, 80));
		assertTrue(WatchdogRules.stalled(80, 80));
		assertTrue(WatchdogRules.replanStorm(6, 6));
		assertFalse(WatchdogRules.replanStorm(2, 6));
		assertTrue(WatchdogRules.planningTooLong(40, 40));
		assertTrue(WatchdogRules.loopedPath(3, 3));
	}
}
