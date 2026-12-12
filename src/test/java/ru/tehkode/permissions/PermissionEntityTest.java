package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PermissionEntityTest {
	@Test
	public void nonInheritablePermissionStillAppliesToItsOwnerAndDirectParents() {
		assertTrue(PermissionEntity.isNonInheritablePermissionVisible(true, false));
		assertTrue(PermissionEntity.isNonInheritablePermissionVisible(false, true));
		assertFalse(PermissionEntity.isNonInheritablePermissionVisible(false, false));
	}

	@Test
	public void timedPermissionLifetimeNeverReturnsNegativeValues() {
		assertEquals(0, PermissionEntity.remainingTimedPermissionLifetime(null, 100));
		assertEquals(0, PermissionEntity.remainingTimedPermissionLifetime(99L, 100));
		assertEquals(0, PermissionEntity.remainingTimedPermissionLifetime(100L, 100));
		assertEquals(5, PermissionEntity.remainingTimedPermissionLifetime(105L, 100));
	}

	@Test
	public void defaultWorldFallsBackToGlobalContextWhenNoWorldsAreLoaded() {
		assertNull(PermissionEntity.firstWorldNameOrNull(java.util.Collections.<org.bukkit.World>emptyList()));
	}
}
