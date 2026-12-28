package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreKindTest {
	@Test
	void vanillaOresMapToFamilies() {
		assertEquals(OreKind.DIAMOND, OreKind.ofPath("diamond_ore"));
		assertEquals(OreKind.DIAMOND, OreKind.ofPath("deepslate_diamond_ore"));
		assertEquals(OreKind.IRON, OreKind.ofPath("iron_ore"));
		assertEquals(OreKind.DEBRIS, OreKind.ofPath("ancient_debris"));
		assertEquals(OreKind.OTHER, OreKind.ofPath("tin_ore"));
		assertNull(OreKind.ofPath("stone"));
		assertNull(OreKind.ofPath("chest"));
	}

	@Test
	void dropsMatchOnlyThatOre() {
		assertTrue(OreKind.DIAMOND.matchesDropPath("diamond"));
		assertFalse(OreKind.DIAMOND.matchesDropPath("diamond_pickaxe"));
		assertFalse(OreKind.DIAMOND.matchesDropPath("diamond_block"));
		assertFalse(OreKind.DIAMOND.matchesDropPath("coal"));
		assertTrue(OreKind.IRON.matchesDropPath("raw_iron"));
		assertFalse(OreKind.IRON.matchesDropPath("iron_ingot"));
	}

	@Test
	void coalDoesNotStealDiamond() {
		assertEquals(OreKind.COAL, OreKind.ofPath("coal_ore"));
		assertFalse(OreKind.COAL.matchesBlockPath("diamond_ore"));
	}
}
