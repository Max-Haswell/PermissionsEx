package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PermissionUserTest {

	@Test
	public void recognizesWellFormedTimedGroupOption() {
		assertEquals("moderator", PermissionUser.getTimedGroupName("group-moderator-until"));
	}

	@Test
	public void ignoresOptionsMissingEitherTimedGroupMarker() {
		assertNull(PermissionUser.getTimedGroupName("group-moderator"));
		assertNull(PermissionUser.getTimedGroupName("mute-until"));
		assertNull(PermissionUser.getTimedGroupName("unrelated-option"));
	}

	@Test
	public void ignoresEmptyOrNullGroupNames() {
		assertNull(PermissionUser.getTimedGroupName("group--until"));
		assertNull(PermissionUser.getTimedGroupName("group-until"));
		assertNull(PermissionUser.getTimedGroupName(null));
	}

	@Test
	public void cacheKeysDoNotCollideWhenPartsContainSeparators() {
		assertFalse(PermissionUser.cacheKey("world|extra", "option")
				.equals(PermissionUser.cacheKey("world", "extra|option")));
		assertFalse(PermissionUser.cacheKey(null, "name")
				.equals(PermissionUser.cacheKey("null", "name")));
	}

	@Test
	public void groupMembershipNamesAreComparedCaseInsensitively() {
		java.util.List<String> groups = new java.util.ArrayList<>(java.util.Arrays.asList("Admins", "admins", "Members"));

		assertTrue(PermissionUser.containsGroupIdentifier(groups, "ADMINs"));
		assertTrue(PermissionUser.removeGroupIdentifier(groups, "aDmInS"));
		assertEquals(java.util.Collections.singletonList("Members"), groups);
		assertFalse(PermissionUser.removeGroupIdentifier(groups, "admins"));
	}

	@Test
	public void detectsRemovedMembershipsCaseInsensitively() {
		assertEquals(java.util.Collections.singletonList("Members"),
				PermissionUser.getRemovedGroupIdentifiers(
						java.util.Arrays.asList("Admins", "Members", "members", null),
						java.util.Collections.singletonList("admins")));
	}

	@Test
	public void treatsNullReplacementMembershipsAsClearingAllGroups() {
		assertEquals(java.util.Arrays.asList("Admins", "Members"),
				PermissionUser.getRemovedGroupIdentifiers(java.util.Arrays.asList("Admins", "Members"), null));
	}

	@Test
	public void findsTimedGroupOptionsWithoutDependingOnGroupNameCase() {
		java.util.Map<String, String> options = new java.util.HashMap<>();
		options.put("group-Admins-until", "123");
		options.put("group-members-until", "456");
		options.put("some-group-admins-until", "789");

		assertEquals(java.util.Collections.singletonList("group-Admins-until"),
				PermissionUser.getTimedGroupOptions(options, "admins"));
	}
}
