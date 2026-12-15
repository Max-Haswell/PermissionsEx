package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PromotionCommandsTest {
	@Test
	public void rejectsMissingOrVirtualGroupsBeforeChangingTheirRank() {
		assertTrue(PromotionCommands.shouldRejectMissingGroup(true));
		assertFalse(PromotionCommands.shouldRejectMissingGroup(false));
	}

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
