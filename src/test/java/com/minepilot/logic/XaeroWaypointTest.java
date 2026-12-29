package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XaeroWaypointTest {
	@Test
	void parsesCurrentAndOldLines() {
		XaeroWaypoint w = XaeroWaypoint.parseLine(
			"waypoint:Home:H:100:64:-20:1:false:0:gui.xaero_default:false:0:false:false",
			"overworld"
		);
		assertNotNull(w);
		assertEquals("Home", w.name);
		assertEquals(100, w.x);
		assertEquals(64, w.y);
		assertEquals(-20, w.z);
		assertFalse(w.disabled);
		assertFalse(w.death);
		XaeroWaypoint death = XaeroWaypoint.parseLine("waypoint:Death:D:1:2:3:0:false:1:gui.xaero_default", "nether");
		assertNotNull(death);
		assertTrue(death.death);
		assertFalse(death.usable(false, false));
		assertTrue(death.usable(true, false));
	}

	@Test
	void matchesAndOrdersNearest() {
		XaeroWaypoint a = XaeroWaypoint.parseLine("waypoint:Alpha:A:0:64:0:1:false:0:gui.xaero_default", "overworld");
		XaeroWaypoint b = XaeroWaypoint.parseLine("waypoint:Base:B:40:64:0:1:false:0:gui.xaero_default", "overworld");
		XaeroWaypoint c = XaeroWaypoint.parseLine("waypoint:Camp:C:10:64:0:1:false:0:gui.xaero_default", "overworld");
		List<XaeroWaypoint> all = List.of(a, b, c);
		assertEquals("Base", XaeroWaypoint.match(all, "ba").name);
		List<XaeroWaypoint> tour = XaeroWaypoint.nearestOrder(all, 8, 64, 0);
		assertEquals("Camp", tour.get(0).name);
		assertEquals("Alpha", tour.get(1).name);
		assertEquals("Base", tour.get(2).name);
	}

	@Test
	void dimensionKeys() {
		assertTrue(XaeroWaypoint.sameDimension("dim%0", "minecraft:overworld"));
		assertTrue(XaeroWaypoint.sameDimension("dim%-1", "the_nether"));
		assertFalse(XaeroWaypoint.sameDimension("dim%0", "the_nether"));
	}
}
