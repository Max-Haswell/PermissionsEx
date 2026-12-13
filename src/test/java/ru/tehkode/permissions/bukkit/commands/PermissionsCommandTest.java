package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class PermissionsCommandTest {
	@Test
	public void targetPermissionUsesCanonicalGroupForUniquePrefix() {
		assertEquals("administrators", PermissionsCommand.canonicalizeGroupPermissionArgument(
				"admin", Collections.singleton("administrators")));
	}

	@Test
	public void exactGroupNameWinsOverOtherPrefixMatches() {
		assertEquals("admin", PermissionsCommand.canonicalizeGroupPermissionArgument(
				"admin", Arrays.asList("admin", "administrator")));
	}

	@Test
	public void explicitGroupNameDoesNotUsePrefixMatching() {
		assertEquals("admin", PermissionsCommand.canonicalizeGroupPermissionArgument(
				"#admin", Collections.singleton("administrator")));
	}

	@Test
	public void ambiguousPrefixRemainsUnresolvedForTheCommandHandler() {
		assertEquals("adm", PermissionsCommand.canonicalizeGroupPermissionArgument(
				"adm", Arrays.asList("admin", "administrator")));
	}
}
