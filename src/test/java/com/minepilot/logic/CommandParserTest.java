package com.minepilot.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParserTest {
	@Test
	void parsesGotoAndMine() {
		CommandParser.Parsed g = CommandParser.parse(".goto 10 64 -4");
		assertTrue(g.ok());
		assertEquals("goto", g.name);
		assertEquals("10", g.args[0]);
		CommandParser.Parsed m = CommandParser.parse("mine diamond_ore");
		assertTrue(m.ok());
		assertEquals("diamond", CommandParser.oreName(m.args[0]));
		assertTrue(CommandParser.parse(".stop").ok());
		assertFalse(CommandParser.parse(".goto 1 2").ok());
		assertFalse(CommandParser.parse(".mine cheese").ok());
		assertFalse(CommandParser.parse(".nope").ok());
		assertTrue(CommandParser.isCommand(".help"));
		assertFalse(CommandParser.isCommand("hello"));
		assertTrue(CommandParser.suggest(".st").contains(".stop"));
		assertTrue(CommandParser.parse(".xray").ok());
		assertTrue(CommandParser.suggest(".xr").contains(".xray"));
		assertTrue(CommandParser.parse(".goto Home").ok());
		assertTrue(CommandParser.parse(".tour").ok());
		assertTrue(CommandParser.parse(".wp").ok());
		assertFalse(CommandParser.coords(CommandParser.parse(".goto Home").args));
		assertTrue(CommandParser.coords(CommandParser.parse(".goto 10 64 -4").args));
		assertEquals("debris", CommandParser.oreName("ancient_debris"));
	}
}
