package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class UserCommandsTest {
	@Test
	public void virtualUserDeletionIsAbortCondition() {
		assertTrue(UserCommands.shouldAbortVirtualUserDeletion(true));
		assertFalse(UserCommands.shouldAbortVirtualUserDeletion(false));
	}

	@Test
	public void cleanupAbortsWhenGroupDoesNotExist() {
		assertTrue(UserCommands.shouldAbortCleanup(true));
		assertFalse(UserCommands.shouldAbortCleanup(false));
	}

	@Test
	public void cleanupThresholdUsesThirtyDayDefaultAndSafeLongArithmetic() {
		assertEquals(30L * 86400L, UserCommands.DEFAULT_CLEANUP_THRESHOLD_SECONDS);
		assertEquals(30L * 86400L, UserCommands.cleanupThresholdSeconds("30"));
		assertEquals(0L, UserCommands.cleanupThresholdSeconds("0"));
		assertEquals(2147483648L, UserCommands.parseLastLoginTimestamp("2147483648"));
		assertEquals(0L, UserCommands.parseLastLoginTimestamp("invalid"));
	}

	@Test
	public void cleanupThresholdRejectsNegativeAndOverflowingDayCounts() {
		assertInvalidThreshold("-1");
		assertInvalidThreshold("106751991167301");
	}

	private void assertInvalidThreshold(String days) {
		try {
			UserCommands.cleanupThresholdSeconds(days);
			fail("expected invalid cleanup threshold: " + days);
		} catch (NumberFormatException expected) { }
	}

	@Test
	public void missingPermissionMessageShowsRequestedPermissionAndWellFormedPlayerName() {
		assertEquals("Permission \"example.node\" has not been set for player \"Alice (uuid)\".",
				UserCommands.formatMissingPermissionMessage("example.node", "Alice (uuid)"));
	}
}
