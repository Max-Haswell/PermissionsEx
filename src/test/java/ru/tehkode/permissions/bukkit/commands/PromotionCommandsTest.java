package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PromotionCommandsTest {
	@Test
	public void parsesIntegerRanksWithSurroundingWhitespace() {
		assertEquals(Integer.valueOf(4), PromotionCommands.parseRank(" 4 "));
	}

	@Test
	public void rejectsInvalidAndMissingRanks() {
		assertNull(PromotionCommands.parseRank("four"));
		assertNull(PromotionCommands.parseRank(null));
	}
}
