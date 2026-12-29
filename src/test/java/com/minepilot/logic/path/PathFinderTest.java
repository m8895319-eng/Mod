package com.minepilot.logic.path;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathFinderTest {
	@Test
	void straightLine() {
		PathGrid g = floor(12, 4, 4);
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(10, 1, 1), PathLimits.defaults());
		assertTrue(r.ok);
		assertTrue(r.length() >= 9);
		assertEquals(10, r.end().x);
	}

	@Test
	void goesAroundWall() {
		PathGrid g = floor(12, 4, 8);
		for (int z = 0; z < 8; z++) {
			if (z != 6) {
				g.set(5, 1, z, PathGrid.BLOCKED);
			}
		}
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(9, 1, 1), PathLimits.defaults());
		assertTrue(r.ok, r.reason);
		boolean viaHole = false;
		for (PathPos p : r.path) {
			if (p.x == 5 && p.z == 6) {
				viaHole = true;
			}
		}
		assertTrue(viaHole);
	}

	@Test
	void deadEndThenAround() {
		PathGrid g = floor(10, 4, 8);
		for (int x = 2; x <= 6; x++) {
			g.set(x, 1, 3, PathGrid.BLOCKED);
		}
		for (int z = 0; z <= 3; z++) {
			g.set(6, 1, z, PathGrid.BLOCKED);
		}
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(8, 1, 1), PathLimits.defaults());
		assertTrue(r.ok, r.reason);
	}

	@Test
	void stairsUp() {
		PathGrid g = new PathGrid(0, 0, 0, 8, 6, 4);
		fillWalk(g, 1);
		g.set(3, 1, 1, PathGrid.BREAK);
		g.set(3, 2, 1, PathGrid.WALK);
		g.set(4, 2, 1, PathGrid.WALK);
		g.set(5, 2, 1, PathGrid.WALK);
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(5, 2, 1), PathLimits.defaults());
		assertTrue(r.ok, r.reason);
		assertEquals(2, r.end().y);
	}

	@Test
	void stairsDown() {
		PathGrid g = new PathGrid(0, 0, 0, 8, 6, 4);
		fillWalk(g, 2);
		g.set(3, 2, 1, PathGrid.WALK);
		g.set(4, 1, 1, PathGrid.WALK);
		g.set(5, 1, 1, PathGrid.WALK);
		PathResult r = PathFinder.find(g, new PathPos(1, 2, 1), new PathPos(5, 1, 1), PathLimits.defaults());
		assertTrue(r.ok, r.reason);
		assertEquals(1, r.end().y);
	}

	@Test
	void noPathWhenEnclosed() {
		PathGrid g = floor(8, 4, 8);
		for (int x = 2; x <= 4; x++) {
			for (int z = 2; z <= 4; z++) {
				if (x == 2 || x == 4 || z == 2 || z == 4) {
					g.set(x, 1, z, PathGrid.BLOCKED);
				}
			}
		}
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(3, 1, 3), PathLimits.defaults());
		assertFalse(r.ok);
		assertEquals("no_path", r.reason);
	}

	@Test
	void respectsNodeBudget() {
		PathGrid g = floor(40, 3, 40);
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(35, 1, 35), new PathLimits(30, 1000, 256));
		assertFalse(r.ok);
		assertEquals("budget", r.reason);
		assertTrue(r.nodes <= 30);
	}

	@Test
	void oreGoalStandsBeside() {
		PathGrid g = floor(8, 4, 8);
		g.set(5, 1, 4, PathGrid.ORE);
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(5, 1, 4), PathLimits.defaults());
		assertTrue(r.ok, r.reason);
		PathPos end = r.end();
		int md = Math.abs(end.x - 5) + Math.abs(end.z - 4);
		assertEquals(1, md);
	}

	@Test
	void startEqualsStandIsEmptyish() {
		PathGrid g = floor(6, 3, 6);
		PathResult r = PathFinder.find(g, new PathPos(2, 1, 2), new PathPos(2, 1, 2), PathLimits.defaults());
		assertTrue(r.ok);
		assertEquals(1, r.length());
	}

	@Test
	void clampsFarGoalOntoGridEdge() {
		PathGrid g = floor(8, 4, 8);
		PathPos c = PathFinder.clampGoal(g, new PathPos(100, 1, 3));
		assertEquals(7, c.x);
		assertEquals(1, c.y);
		assertEquals(3, c.z);
		PathPos inside = PathFinder.clampGoal(g, new PathPos(2, 1, 2));
		assertEquals(2, inside.x);
	}

	@Test
	void neverRevisitsForever() {
		PathGrid g = floor(16, 4, 16);
		PathResult r = PathFinder.find(g, new PathPos(1, 1, 1), new PathPos(12, 1, 12), new PathLimits(8000, 50, 256));
		assertTrue(r.ok, r.reason);
		Set<String> seen = new HashSet<>();
		for (PathPos p : r.path) {
			assertTrue(seen.add(p.x + "," + p.y + "," + p.z), "duplicate step");
		}
	}

	private static PathGrid floor(int sx, int sy, int sz) {
		PathGrid g = new PathGrid(0, 0, 0, sx, sy, sz);
		fillWalk(g, 1);
		return g;
	}

	private static void fillWalk(PathGrid g, int y) {
		for (int x = 0; x < g.sx; x++) {
			for (int z = 0; z < g.sz; z++) {
				g.set(x, y, z, PathGrid.WALK);
			}
		}
	}
}
