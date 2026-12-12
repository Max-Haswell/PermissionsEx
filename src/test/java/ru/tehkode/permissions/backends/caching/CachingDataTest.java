package ru.tehkode.permissions.backends.caching;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsUserData;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CachingDataTest {
	@Test
	public void nullablePermissionAndParentWritesAreTreatedAsEmptyLists() {
		final List<List<String>> permissionWrites = new ArrayList<>();
		final List<List<String>> parentWrites = new ArrayList<>();
		final QueuedExecutor executor = new QueuedExecutor();
		PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(),
				new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getPermissionsMap".equals(method.getName())
								|| "getOptionsMap".equals(method.getName())
								|| "getParentsMap".equals(method.getName())) return Collections.emptyMap();
						if ("setPermissions".equals(method.getName())) {
							permissionWrites.add(new ArrayList<>((List<String>) args[0]));
							return null;
						}
						if ("setParents".equals(method.getName())) {
							parentWrites.add(new ArrayList<>((List<String>) args[0]));
							return null;
						}
						throw new UnsupportedOperationException(method.getName());
					}
				});
		CachingUserData data = new CachingUserData(backing, executor, new Object());

		data.setPermissions(null, "nether");
		data.setParents(null, "nether");
		assertTrue(data.getPermissions("nether").isEmpty());
		assertTrue(data.getParents("nether").isEmpty());

		executor.runNext();
		executor.runNext();
		assertEquals(Collections.singletonList(Collections.<String>emptyList()), permissionWrites);
		assertEquals(Collections.singletonList(Collections.<String>emptyList()), parentWrites);
	}

	@Test
	public void concurrentWritesPersistInTheSameOrderAsTheCache() throws Exception {
		final List<List<String>> permissionWrites = Collections.synchronizedList(new ArrayList<List<String>>());
		final ReorderingExecutor executor = new ReorderingExecutor();
		PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(),
				new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getPermissionsMap".equals(method.getName())) return Collections.emptyMap();
						if ("setPermissions".equals(method.getName())) {
							permissionWrites.add(new ArrayList<>((List<String>) args[0]));
							return null;
						}
						throw new UnsupportedOperationException(method.getName());
					}
				});
		final CachingUserData data = new CachingUserData(backing, executor, new Object());
		final AtomicReference<Throwable> failure = new AtomicReference<>();
		Thread first = new Thread(new Runnable() {
			@Override public void run() {
				try { data.setPermissions(Collections.singletonList("first"), "world"); }
				catch (Throwable t) { failure.set(t); }
			}
		});
		first.start();
		assertTrue(executor.awaitFirstSubmission());
		Thread second = new Thread(new Runnable() {
			@Override public void run() {
				try { data.setPermissions(Collections.singletonList("second"), "world"); }
				catch (Throwable t) { failure.set(t); }
			}
		});
		second.start();
		first.join(2000);
		second.join(2000);
		assertTrue("writes should finish", !first.isAlive() && !second.isAlive());
		if (failure.get() != null) throw new AssertionError(failure.get());

		executor.runAll();
		assertEquals(data.getPermissions("world"), permissionWrites.get(permissionWrites.size() - 1));
	}

	@Test
	public void emptyOptionValuesAreTreatedAsRemovalsInCacheAndBackingData() {
		final List<String> persistedValues = new ArrayList<>();
		final QueuedExecutor executor = new QueuedExecutor();
		PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(),
				new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
				public Object invoke(Object proxy, Method method, Object[] args) {
					if ("getPermissionsMap".equals(method.getName())
							|| "getParentsMap".equals(method.getName())) return Collections.emptyMap();
					if ("getOptionsMap".equals(method.getName())) {
						return Collections.singletonMap(null, Collections.singletonMap("prefix", ""));
					}
					if ("setOption".equals(method.getName())) {
						persistedValues.add((String) args[1]);
						return null;
					}
					throw new UnsupportedOperationException(method.getName());
				}
				});
		CachingUserData data = new CachingUserData(backing, executor, new Object());

		assertNull(data.getOption("prefix", null));
		data.setOption("prefix", "", null);
		assertNull(data.getOption("prefix", null));
		executor.runNext();
		assertEquals(Collections.singletonList(null), persistedValues);
	}

	@Test
	public void worldsReflectPendingCachedOptionWritesAndRemovals() {
		final QueuedExecutor executor = new QueuedExecutor();
		PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(),
				new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
				public Object invoke(Object proxy, Method method, Object[] args) {
					if ("getPermissionsMap".equals(method.getName())
							|| "getOptionsMap".equals(method.getName())
							|| "getParentsMap".equals(method.getName())) return Collections.emptyMap();
					if ("getWorlds".equals(method.getName())) return Collections.emptySet();
					if ("setOption".equals(method.getName())) return null;
					throw new UnsupportedOperationException(method.getName());
				}
				});
		CachingUserData data = new CachingUserData(backing, executor, new Object());

		data.setOption("prefix", "[N]", "nether");
		assertTrue(data.getWorlds().contains("nether"));

		data.setOption("prefix", null, "nether");
		assertTrue(data.getWorlds().isEmpty());
	}

	@Test
	public void removeRunsAfterEarlierQueuedWrites() throws Exception {
		final List<String> operations = new ArrayList<>();
		final QueuedExecutor executor = new QueuedExecutor();
		PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
				PermissionsUserData.class.getClassLoader(),
				new Class<?>[] {PermissionsUserData.class},
				new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getOptionsMap".equals(method.getName())) {
							return Collections.emptyMap();
						}
						if ("setOption".equals(method.getName())) {
							operations.add("write");
						return null;
						}
						if ("remove".equals(method.getName())) {
							operations.add("remove");
						return null;
						}
						throw new UnsupportedOperationException(method.getName());
					}
				});
		final CachingUserData data = new CachingUserData(backing, executor, new Object());
		data.setOption("key", "value", null);

		final AtomicReference<Throwable> failure = new AtomicReference<>();
		Thread remover = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					data.remove();
				} catch (Throwable t) {
					failure.set(t);
				}
			}
		});
		remover.start();

		assertTrue("remove should be queued behind the pending write", executor.awaitTwoTasks());
		executor.runNext();
		executor.runNext();
		remover.join(1000);
		assertTrue("remove should complete after queued operations", !remover.isAlive());
		if (failure.get() != null) {
			throw new AssertionError(failure.get());
		}
		assertEquals(java.util.Arrays.asList("write", "remove"), operations);
	}

	private static class ReorderingExecutor implements Executor {
		private final BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
		private final CountDownLatch firstSubmission = new CountDownLatch(1);
		private final CountDownLatch secondSubmission = new CountDownLatch(1);
		private int submissions;

		@Override
		public void execute(Runnable command) {
			int submission;
			synchronized (this) {
				submission = ++submissions;
			}
			if (submission == 1) {
				firstSubmission.countDown();
				try {
					secondSubmission.await(150, TimeUnit.MILLISECONDS);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new RuntimeException(e);
				}
			} else if (submission == 2) {
				secondSubmission.countDown();
			}
			tasks.add(command);
		}

		private boolean awaitFirstSubmission() throws InterruptedException {
			return firstSubmission.await(1, TimeUnit.SECONDS);
		}

		private void runAll() {
			Runnable task;
			while ((task = tasks.poll()) != null) task.run();
		}
	}

	private static class QueuedExecutor implements Executor {
		private final BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
		private final CountDownLatch twoTasks = new CountDownLatch(2);

		@Override
		public void execute(Runnable command) {
			tasks.add(command);
			twoTasks.countDown();
		}

		private boolean awaitTwoTasks() throws InterruptedException {
			return twoTasks.await(1, TimeUnit.SECONDS);
		}

		private void runNext() {
			Runnable task = tasks.poll();
			if (task == null) {
				throw new AssertionError("Expected a queued operation");
			}
			task.run();
		}
	}
}
