package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertFalse;

public class PermissionsExAvailabilityTest {
	@Test
	public void unavailableBeforePluginInitialization() throws Exception {
		Field instance = PermissionsEx.class.getDeclaredField("instance");
		instance.setAccessible(true);
		Object original = instance.get(null);
		try {
			instance.set(null, null);
			assertFalse(PermissionsEx.isAvailable());
		} finally {
			instance.set(null, original);
		}
	}
}
