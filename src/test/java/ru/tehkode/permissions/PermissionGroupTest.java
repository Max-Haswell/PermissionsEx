package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PermissionGroupTest {
	@Test
	public void nullEmptyAndDefaultLaddersClearTheOverride() {
		assertNull(PermissionGroup.normalizeRankLadder(null));
		assertNull(PermissionGroup.normalizeRankLadder(""));
		assertNull(PermissionGroup.normalizeRankLadder("default"));
	}

	@Test
	public void preservesNamedLadders() {
		assertEquals("staff", PermissionGroup.normalizeRankLadder("staff"));
	}
}
