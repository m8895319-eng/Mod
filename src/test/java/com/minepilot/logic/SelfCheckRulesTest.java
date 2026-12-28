package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelfCheckRulesTest {
	@Test
	void walkBlockedTriesOtherPathsThenAbandons() {
		assertEquals(SelfCheckRules.Plan.KEEP, SelfCheckRules.next(SelfCheckRules.Symptom.OK, 9));
		assertEquals(SelfCheckRules.Plan.SIDESTEP, SelfCheckRules.next(SelfCheckRules.Symptom.WALK_BLOCKED, 0));
		assertEquals(SelfCheckRules.Plan.JUMP, SelfCheckRules.next(SelfCheckRules.Symptom.WALK_BLOCKED, 1));
		assertEquals(SelfCheckRules.Plan.TUNNEL, SelfCheckRules.next(SelfCheckRules.Symptom.WALK_BLOCKED, 2));
		assertEquals(SelfCheckRules.Plan.ABANDON, SelfCheckRules.next(SelfCheckRules.Symptom.WALK_BLOCKED, 3));
	}

	@Test
	void otherSymptomsHaveFallbacks() {
		assertEquals(SelfCheckRules.Plan.JUMP, SelfCheckRules.next(SelfCheckRules.Symptom.NO_MOVE, 0));
		assertEquals(SelfCheckRules.Plan.REAIM, SelfCheckRules.next(SelfCheckRules.Symptom.AIM_MISS, 0));
		assertEquals(SelfCheckRules.Plan.TUNNEL, SelfCheckRules.next(SelfCheckRules.Symptom.AIM_MISS, 2));
		assertEquals(SelfCheckRules.Plan.RELAX_TOOL, SelfCheckRules.next(SelfCheckRules.Symptom.MINE_STUCK, 0));
		assertEquals(SelfCheckRules.Plan.RELAX_TOOL, SelfCheckRules.next(SelfCheckRules.Symptom.NO_TOOL, 0));
		assertEquals(SelfCheckRules.Plan.ABANDON, SelfCheckRules.next(SelfCheckRules.Symptom.NO_TOOL, 1));
		assertEquals(SelfCheckRules.Plan.WIDEN, SelfCheckRules.next(SelfCheckRules.Symptom.NO_TARGET, 0));
		assertEquals(SelfCheckRules.Plan.NEXT_STRATEGY, SelfCheckRules.next(SelfCheckRules.Symptom.NO_TARGET, 1));
		assertEquals(SelfCheckRules.Plan.RESCAN, SelfCheckRules.next(SelfCheckRules.Symptom.NO_TARGET, 2));
	}

	@Test
	void rotatesSearchAndWidens() {
		assertEquals(SearchStrategy.BALANCED, SelfCheckRules.nextStrategy(SearchStrategy.NEAREST));
		assertEquals(SearchStrategy.PRIORITY, SelfCheckRules.nextStrategy(SearchStrategy.BALANCED));
		assertEquals(SearchStrategy.VEIN, SelfCheckRules.nextStrategy(SearchStrategy.PRIORITY));
		assertEquals(SearchStrategy.PATH_COST, SelfCheckRules.nextStrategy(SearchStrategy.VEIN));
		assertEquals(SearchStrategy.NEAREST, SelfCheckRules.nextStrategy(SearchStrategy.PATH_COST));
		assertEquals(32, SelfCheckRules.widenRadius(24, 32));
		assertEquals(32, SelfCheckRules.widenRadius(32, 32));
		assertEquals(60, SelfCheckRules.failCooldown(0));
		assertEquals(18, SelfCheckRules.lookCap(true));
		assertEquals(7, SelfCheckRules.lookCap(false));
		assertTrue(SelfCheckRules.progress(true, false, false));
		assertFalse(SelfCheckRules.progress(false, false, false));
	}
}
