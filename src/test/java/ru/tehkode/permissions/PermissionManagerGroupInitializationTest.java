package ru.tehkode.permissions;

import org.bukkit.configuration.MemoryConfiguration;
import org.junit.Test;
import ru.tehkode.permissions.backends.PermissionBackend;
import ru.tehkode.permissions.backends.memory.MemoryBackend;
import ru.tehkode.permissions.bukkit.PermissionsExConfig;
import ru.tehkode.permissions.events.PermissionEvent;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Logger;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PermissionManagerGroupInitializationTest {
	@Test
	public void concurrentUserLookupKeepsOneCachedInstance() throws Exception {
		MemoryConfiguration rawConfig = new MemoryConfiguration();
		rawConfig.set("permissions.backend", "memory");
		PermissionBackend.registerBackendAlias("memory", MemoryBackend.class);
		final NativeInterface nativeInterface = new TestNativeInterface() {
			@Override public String UUIDToName(UUID uid) { return "legacy-name"; }
		};
		final PermissionManager manager = new PermissionManager(new PermissionsExConfig(rawConfig, null),
				Logger.getAnonymousLogger(), nativeInterface);
		final PermissionBackend previousBackend = manager.backend;
		final CountDownLatch lookupsReady = new CountDownLatch(2);
		final CountDownLatch continueLookups = new CountDownLatch(1);
		manager.backend = new BlockingUserBackend(manager, rawConfig, lookupsReady, continueLookups);
		previousBackend.close();

		ExecutorService callers = Executors.newFixedThreadPool(2);
		final UUID userId = UUID.randomUUID();
		try {
			Future<PermissionUser> first = callers.submit(new Callable<PermissionUser>() {
				@Override public PermissionUser call() { return manager.getUser(userId); }
			});
			Future<PermissionUser> second = callers.submit(new Callable<PermissionUser>() {
				@Override public PermissionUser call() { return manager.getUser(userId); }
			});
			assertTrue("concurrent user lookups did not reach the backend", lookupsReady.await(5, TimeUnit.SECONDS));
			continueLookups.countDown();

			PermissionUser firstUser = first.get(5, TimeUnit.SECONDS);
			PermissionUser secondUser = second.get(5, TimeUnit.SECONDS);
			assertSame(firstUser, secondUser);
			assertSame(firstUser, manager.getUser(userId));
		} finally {
			continueLookups.countDown();
			callers.shutdownNow();
			manager.end();
		}
	}

	@Test
	public void concurrentLookupWaitsUntilGroupInitializationCompletes() throws Exception {
		MemoryConfiguration rawConfig = new MemoryConfiguration();
		rawConfig.set("permissions.backend", "memory");
		PermissionBackend.registerBackendAlias("memory", MemoryBackend.class);
		final PermissionManager manager = new PermissionManager(new PermissionsExConfig(rawConfig, null),
				Logger.getAnonymousLogger(), new TestNativeInterface());
		final CountDownLatch initializationEntered = new CountDownLatch(1);
		final CountDownLatch finishInitialization = new CountDownLatch(1);
		ExecutorService callers = Executors.newFixedThreadPool(2);
		try {
			manager.backend = new BlockingGroupBackend(manager, rawConfig, initializationEntered, finishInitialization);
			Future<PermissionGroup> first = callers.submit(new Callable<PermissionGroup>() {
				@Override public PermissionGroup call() { return manager.getGroup("blocked"); }
			});
			assertTrue("group initialization did not start", initializationEntered.await(5, TimeUnit.SECONDS));

			final CountDownLatch secondCallStarted = new CountDownLatch(1);
			Future<PermissionGroup> second = callers.submit(new Callable<PermissionGroup>() {
				@Override public PermissionGroup call() {
					secondCallStarted.countDown();
					return manager.getGroup("BLOCKED");
				}
			});
			assertTrue(secondCallStarted.await(5, TimeUnit.SECONDS));
			try {
				second.get(150, TimeUnit.MILLISECONDS);
				fail("lookup returned an incompletely initialized group");
			} catch (TimeoutException expected) {
				// The second caller must wait for the first caller to finish initialization.
			}

			finishInitialization.countDown();
			PermissionGroup initialized = first.get(5, TimeUnit.SECONDS);
			assertSame(initialized, second.get(5, TimeUnit.SECONDS));
		} finally {
			finishInitialization.countDown();
			callers.shutdownNow();
			manager.end();
		}
	}

	private static class BlockingUserBackend extends MemoryBackend {
		private final CountDownLatch lookupsReady;
		private final CountDownLatch continueLookups;

		private BlockingUserBackend(PermissionManager manager, MemoryConfiguration config,
				CountDownLatch lookupsReady, CountDownLatch continueLookups) throws Exception {
			super(manager, config);
			this.lookupsReady = lookupsReady;
			this.continueLookups = continueLookups;
		}

		@Override
		public PermissionsUserData getUserData(String userName) {
			PermissionsUserData data = super.getUserData(userName);
			lookupsReady.countDown();
			try {
				if (!continueLookups.await(5, TimeUnit.SECONDS)) {
					throw new IllegalStateException("test timed out waiting to release user lookups");
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("user lookup interrupted", e);
			}
			return data;
		}
	}

	private static class BlockingGroupBackend extends MemoryBackend {
		private final CountDownLatch initializationEntered;
		private final CountDownLatch finishInitialization;

		private BlockingGroupBackend(PermissionManager manager, MemoryConfiguration config,
				CountDownLatch initializationEntered, CountDownLatch finishInitialization) throws Exception {
			super(manager, config);
			this.initializationEntered = initializationEntered;
			this.finishInitialization = finishInitialization;
		}

		@Override
		public PermissionsGroupData getGroupData(String groupName) {
			final PermissionsGroupData data = super.getGroupData(groupName);
			return (PermissionsGroupData) Proxy.newProxyInstance(PermissionsGroupData.class.getClassLoader(),
					new Class<?>[] { PermissionsGroupData.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
						if ("getOption".equals(method.getName()) && args != null && "debug".equals(args[0])
								&& initializationEntered.getCount() > 0) {
							initializationEntered.countDown();
							if (!finishInitialization.await(5, TimeUnit.SECONDS)) {
								throw new AssertionError("test timed out waiting to finish initialization");
							}
						}
						try {
							return method.invoke(data, args);
						} catch (InvocationTargetException e) {
							throw e.getCause();
						}
					}
				});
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
