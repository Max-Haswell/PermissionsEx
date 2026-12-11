package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsUserData;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UtilityCommandsTest {
	@Test
	public void uuidConversionLeavesLegacyRecordUnchangedWhenUuidAlreadyExists() {
		final List<String> calls = new ArrayList<>();
		PermissionsUserData data = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(), new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						calls.add(method.getName());
						if ("setIdentifier".equals(method.getName())) return false;
						return null;
					}
				});

		assertFalse(UtilityCommands.migrateUserRecord(data, "uuid", "player"));
		assertEquals(Collections.singletonList("setIdentifier"), calls);
	}

	@Test
	public void uuidConversionUpdatesNameOnlyAfterIdentifierMigrationSucceeds() {
		final List<String> calls = new ArrayList<>();
		PermissionsUserData data = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(), new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						calls.add(method.getName());
						if ("setIdentifier".equals(method.getName())) return true;
						return null;
					}
				});

		assertTrue(UtilityCommands.migrateUserRecord(data, "uuid", "player"));
		assertEquals(java.util.Arrays.asList("setIdentifier", "setOption"), calls);
	}

	@Test
	public void helpPageCountRoundsUpForPartialLastPage() {
		assertEquals(15L, UtilityCommands.getHelpPageCount(57, 4));
	}

	@Test
	public void helpPageCountDoesNotCreateAnEmptyPageForExactDivisions() {
		assertEquals(2L, UtilityCommands.getHelpPageCount(8, 4));
	}

	@Test
	public void helpPageCountHandlesEmptyCommandList() {
		assertEquals(1L, UtilityCommands.getHelpPageCount(0, 4));
	}

	@Test(expected = IllegalArgumentException.class)
	public void helpPageCountRejectsZeroItemsPerPage() {
		UtilityCommands.getHelpPageCount(10, 0);
	}
}
