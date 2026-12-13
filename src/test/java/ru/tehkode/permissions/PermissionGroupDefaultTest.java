package ru.tehkode.permissions;

import org.bukkit.configuration.MemoryConfiguration;
import org.junit.Test;
import ru.tehkode.permissions.backends.PermissionBackend;
import ru.tehkode.permissions.backends.memory.MemoryBackend;
import ru.tehkode.permissions.bukkit.PermissionsExConfig;
import ru.tehkode.permissions.events.PermissionEvent;

import java.util.Collections;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PermissionGroupDefaultTest {
	@Test
	public void missingGroupReferencesDoNotBreakUserHierarchyReads() throws Exception {
		MemoryConfiguration rawConfig = new MemoryConfiguration();
		rawConfig.set("permissions.backend", "memory");
		PermissionBackend.registerBackendAlias("memory", MemoryBackend.class);
		PermissionManager manager = new PermissionManager(new PermissionsExConfig(rawConfig, null),
				Logger.getAnonymousLogger(), new TestNativeInterface());
		try {
			PermissionUser user = manager.getUser("legacy-user");
			user.setParentsIdentifier(Collections.singletonList("missing-group"));

			assertTrue(user.getParents().isEmpty());
			assertTrue(user.getOwnParents().isEmpty());
			assertTrue(user.getParentIdentifiers().isEmpty());
		} finally {
			manager.end();
		}
	}

	@Test
	public void changingDefaultStatusInvalidatesCachedUserMembership() throws Exception {
		MemoryConfiguration rawConfig = new MemoryConfiguration();
		rawConfig.set("permissions.backend", "memory");
		PermissionBackend.registerBackendAlias("memory", MemoryBackend.class);
		PermissionManager manager = new PermissionManager(new PermissionsExConfig(rawConfig, null),
				Logger.getAnonymousLogger(), new TestNativeInterface());
		try {
			String userId = UUID.randomUUID().toString();
			manager.cacheUser(userId, null);
			PermissionUser user = manager.getUser(UUID.fromString(userId));
			PermissionGroup group = manager.getGroup("lobby");

			assertFalse(user.getParents().contains(group)); // Cache the current empty default set.
			group.setDefault(true, null);
			assertTrue(user.getParents().contains(group));

			group.setDefault(false, null);
			assertFalse(user.getParents().contains(group));
		} finally {
			manager.end();
		}
	}

	private static class TestNativeInterface implements NativeInterface {
		private final UUID serverId = UUID.randomUUID();

		@Override public String UUIDToName(UUID uid) { return null; }
		@Override public UUID nameToUUID(String name) { return null; }
		@Override public boolean isOnline(UUID uid) { return false; }
		@Override public UUID getServerUUID() { return serverId; }
		@Override public void callEvent(PermissionEvent event) { }
	}
}
