package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EspRulesTest {
	@Test
	void clampsAndFilters() {
		assertEquals(8, EspRules.radius(1));
		assertEquals(64, EspRules.radius(99));
		assertEquals(20, EspRules.opacity(0));
		assertEquals(200, EspRules.maxHits(999));
		assertTrue(EspRules.shouldScan(6, 6));
		assertFalse(EspRules.shouldScan(5, 6));
		assertTrue(EspRules.inChebyshev(4, 0, -4, 8));
		assertFalse(EspRules.inChebyshev(9, 0, 0, 8));
		assertTrue(EspRules.include(true, true, true));
		assertFalse(EspRules.include(true, true, false));
		assertFalse(EspRules.include(true, false, true));
		assertEquals(0.5F, EspRules.alpha(50), 0.001F);
		assertEquals(3, EspRules.keepNearest(3, 96));
		assertEquals(16, EspRules.keepNearest(40, 8));
		float[] rgb = EspRules.rgb(0xFF5EEAD4);
		assertEquals(0x5E / 255.0F, rgb[0], 0.001F);
	}
}
