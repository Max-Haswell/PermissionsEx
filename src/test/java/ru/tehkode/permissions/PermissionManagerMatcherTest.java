package ru.tehkode.permissions;

import org.bukkit.configuration.MemoryConfiguration;
import org.junit.Test;
import ru.tehkode.permissions.backends.PermissionBackend;
import ru.tehkode.permissions.backends.memory.MemoryBackend;
import ru.tehkode.permissions.bukkit.PermissionsExConfig;
import ru.tehkode.permissions.events.PermissionEvent;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PermissionManagerMatcherTest {
	@Test
	public void replacingMatcherAdvancesGenerationToInvalidateCachedResults() throws Exception {
		MemoryConfiguration rawConfig = new MemoryConfiguration();
		rawConfig.set("permissions.backend", "memory");
		PermissionBackend.registerBackendAlias("memory", MemoryBackend.class);
		PermissionManager manager = new PermissionManager(new PermissionsExConfig(rawConfig, null),
				Logger.getAnonymousLogger(), new TestNativeInterface());
		try {
			long oldGeneration = manager.getPermissionMatcherGeneration();
			assertFalse(PermissionUser.matcherCacheIsStale(oldGeneration, oldGeneration));

			manager.setPermissionMatcher(new PermissionMatcher() {
				@Override public boolean isMatches(String expression, String permission) { return false; }
			});

			long newGeneration = manager.getPermissionMatcherGeneration();
			assertEquals(oldGeneration + 1L, newGeneration);
			assertTrue(PermissionUser.matcherCacheIsStale(oldGeneration, newGeneration));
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
