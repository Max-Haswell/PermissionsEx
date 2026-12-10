package ru.tehkode.permissions.bukkit.regexperms;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertTrue;

public class PermissionListTest {
	@Test
	public void replacingPermissionDetachesOldChildrenMap() {
		Permission oldPermission = new Permission("parent.permission", "", PermissionDefault.TRUE,
				Collections.singletonMap("initial.child", true));
		PermissionList permissions = new PermissionList();
		permissions.put("parent.permission", oldPermission);

		permissions.put("parent.permission", new Permission("parent.permission"));
		oldPermission.getChildren().put("stale.child", true);

		assertTrue(permissions.getParents("stale.child").isEmpty());
	}
}
