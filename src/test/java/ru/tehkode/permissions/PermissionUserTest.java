package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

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
}
