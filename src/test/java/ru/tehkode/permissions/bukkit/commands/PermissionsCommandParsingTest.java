package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class PermissionsCommandParsingTest {
	@Test
	public void trimsCommaSeparatedValuesAndIgnoresEmptyEntries() {
		assertEquals(Arrays.asList("Admins", "Moderators"),
				PermissionsCommand.splitCommaSeparated("  Admins , , Moderators,  "));
	}

	@Test
	public void returnsNoValuesForNullOrWhitespaceInput() {
		assertEquals(Collections.emptyList(), PermissionsCommand.splitCommaSeparated(null));
		assertEquals(Collections.emptyList(), PermissionsCommand.splitCommaSeparated(" ,  , "));
	}
}
