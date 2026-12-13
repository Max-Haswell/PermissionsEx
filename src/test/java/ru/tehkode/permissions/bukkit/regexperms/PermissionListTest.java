package ru.tehkode.permissions.bukkit.regexperms;

import org.bukkit.permissions.Permission;
import org.junit.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PermissionListTest {
	@Test
	public void putAllUpdatesPermissionChildIndex() {
		PermissionList permissions = new PermissionList();
		Permission parent = new TestPermission("audit.parent");
		permissions.put(parent.getName(), parent);

		parent.getChildren().putAll(Collections.singletonMap("audit.child", Boolean.TRUE));

		Collection<Map.Entry<String, Boolean>> parents = permissions.getParents("audit.child");
		assertEquals(1, parents.size());
		assertTrue(parents.contains(new java.util.AbstractMap.SimpleImmutableEntry<String, Boolean>(
				"audit.parent", Boolean.TRUE)));
	}

	private static class TestPermission extends Permission {
		TestPermission(String name) {
			super(name);
		}

		@Override
		public void recalculatePermissibles() {
			// Avoid requiring a live Bukkit server in this unit test.
		}
	}
}
