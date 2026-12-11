package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UtilityCommandsTest {
	@Test
	public void helpPageCountRoundsUpForPartialLastPage() {
		assertEquals(15L, UtilityCommands.getHelpPageCount(57, 4));
	}

	@Test
	public void helpPageCountDoesNotCreateAnEmptyPageForExactDivisions() {
		assertEquals(2L, UtilityCommands.getHelpPageCount(8, 4));
	}

	@Test
	public void helpPageCountHandlesEmptyCommandList() {
		assertEquals(1L, UtilityCommands.getHelpPageCount(0, 4));
	}

	@Test(expected = IllegalArgumentException.class)
	public void helpPageCountRejectsZeroItemsPerPage() {
		UtilityCommands.getHelpPageCount(10, 0);
	}
}
