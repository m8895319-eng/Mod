package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreScanTest {
	@Test
	void radiusOneIsTwentySixNeighbors() {
		Set<String> cells = new HashSet<>();
		int n = OreScan.shells(1, 1000, (dx, dy, dz) -> {
			cells.add(dx + "," + dy + "," + dz);
			return true;
		});
		assertEquals(26, n);
		assertEquals(26, cells.size());
		assertFalse(cells.contains("0,0,0"));
		assertTrue(cells.contains("1,0,0"));
		assertTrue(cells.contains("0,-1,0"));
	}

	@Test
	void budgetStopsEarly() {
		int[] seen = {0};
		OreScan.shells(8, 10, (dx, dy, dz) -> {
			seen[0]++;
			return true;
		});
		assertTrue(seen[0] <= 11);
	}
}
