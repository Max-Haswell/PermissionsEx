package ru.tehkode.permissions;

import org.junit.Test;
import ru.tehkode.permissions.api.PermissionContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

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
	public void permanentPermissionRemovalIgnoresCaseAndRemovesDuplicates() {
		java.util.List<String> permissions = new ArrayList<>(Arrays.asList(
				"Example.Permission", "other.permission", "example.permission"));
		assertTrue(PermissionEntity.removePermissionExpressions(permissions, "EXAMPLE.PERMISSION"));
		assertEquals(Collections.singletonList("other.permission"), permissions);
		assertFalse(PermissionEntity.removePermissionExpressions(permissions, "missing.permission"));
	}

	@Test
	public void timedPermissionIdentityAndRemovalIgnorePermissionCase() {
		assertEquals(PermissionEntity.timedPermissionKey("world", "Example.Permission"),
				PermissionEntity.timedPermissionKey("world", "example.permission"));

		java.util.List<String> permissions = new ArrayList<>(Arrays.asList(
				"Example.Permission", "example.permission", "other.permission"));
		assertTrue(PermissionEntity.removeTimedPermissionName(permissions, "EXAMPLE.PERMISSION"));
		assertEquals(Collections.singletonList("other.permission"), permissions);
		assertFalse(PermissionEntity.removeTimedPermissionName(permissions, "missing.permission"));
	}

	@Test
	public void globalContextPermissionsApplyInAnyWorldButWorldScopesStaySpecific() {
		assertTrue(PermissionEntity.isContextScopeApplicableInWorld(PermissionContext.empty(), "world"));
		assertTrue(PermissionEntity.isContextScopeApplicableInWorld(PermissionContext.empty(), null));
		assertTrue(PermissionEntity.isContextScopeApplicableInWorld(PermissionContext.world("world_nether"), "world_nether"));
		assertFalse(PermissionEntity.isContextScopeApplicableInWorld(PermissionContext.world("world_nether"), "world"));
		assertFalse(PermissionEntity.isContextScopeApplicableInWorld(PermissionContext.world("world_nether"), null));
	}

	@Test
	public void defaultWorldFallsBackToGlobalContextWhenNoWorldsAreLoaded() {
		assertNull(PermissionEntity.firstWorldNameOrNull(java.util.Collections.<org.bukkit.World>emptyList()));
	}
}
