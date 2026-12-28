package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetScoreTest {
	@Test
	void priorityPrefersDiamondOverCloserCoal() {
		double coal = TargetScore.score(SearchStrategy.PRIORITY, 2, 3.0, 0);
		double diamond = TargetScore.score(SearchStrategy.PRIORITY, 5, 8.0, 0);
		assertTrue(diamond > coal);
	}

	@Test
	void nearestPrefersCloserBlock() {
		double near = TargetScore.score(SearchStrategy.NEAREST, 2, 2.0, 0);
		double far = TargetScore.score(SearchStrategy.NEAREST, 5, 12.0, 0);
		assertTrue(near > far);
	}

	@Test
	void balancedPenalizesClimbing() {
		double flat = TargetScore.score(SearchStrategy.BALANCED, 4, 6.0, 0);
		double climb = TargetScore.score(SearchStrategy.BALANCED, 4, 6.0, 8);
		assertTrue(flat > climb);
	}

	@Test
	void pathCostPrefersShorterWalk() {
		double shortWalk = TargetScore.score(SearchStrategy.PATH_COST, 2, 4.0, 1);
		double longWalk = TargetScore.score(SearchStrategy.PATH_COST, 5, 18.0, 1);
		assertTrue(shortWalk > longWalk);
	}
}
