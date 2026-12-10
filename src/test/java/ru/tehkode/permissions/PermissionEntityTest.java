package ru.tehkode.permissions;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PermissionEntityTest {
	@Test
	public void nonInheritablePermissionStillAppliesToItsOwnerAndDirectParents() {
		assertTrue(PermissionEntity.isNonInheritablePermissionVisible(true, false));
		assertTrue(PermissionEntity.isNonInheritablePermissionVisible(false, true));
		assertFalse(PermissionEntity.isNonInheritablePermissionVisible(false, false));
	}
}
