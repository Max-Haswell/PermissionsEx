package ru.tehkode.permissions.backends;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsGroupData;
import ru.tehkode.permissions.PermissionsUserData;
import ru.tehkode.permissions.exceptions.PermissionBackendException;

import java.io.IOException;
import java.io.Writer;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PermissionBackendTest {
	@Test
	public void switchingToSynchronousModeWaitsForEarlierAsyncWrites() throws Exception {
		final TestBackend backend = new TestBackend();
		final CountDownLatch taskStarted = new CountDownLatch(1);
		final CountDownLatch releaseTask = new CountDownLatch(1);
		final CountDownLatch taskFinished = new CountDownLatch(1);
		final CountDownLatch modeSwitched = new CountDownLatch(1);
		final AtomicReference<Throwable> failure = new AtomicReference<>();
		Thread switcher = null;
		try {
			backend.executeAsync(new Runnable() {
				@Override public void run() {
					taskStarted.countDown();
					try {
						releaseTask.await();
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
						failure.set(e);
					} finally {
						taskFinished.countDown();
					}
				}
			});
			assertTrue(taskStarted.await(1, TimeUnit.SECONDS));

			switcher = new Thread(new Runnable() {
				@Override public void run() {
					try {
						backend.setPersistent(false);
					} catch (Throwable t) {
						failure.set(t);
					} finally {
						modeSwitched.countDown();
					}
				}
			});
			switcher.start();

			assertFalse("mode switch must wait for earlier async writes",
					modeSwitched.await(100, TimeUnit.MILLISECONDS));
			releaseTask.countDown();
			assertTrue(taskFinished.await(1, TimeUnit.SECONDS));
			assertTrue(modeSwitched.await(1, TimeUnit.SECONDS));
			if (failure.get() != null) throw new AssertionError(failure.get());

			final Thread caller = Thread.currentThread();
			final AtomicReference<Thread> executionThread = new AtomicReference<>();
			backend.executeAsync(new Runnable() {
				@Override public void run() { executionThread.set(Thread.currentThread()); }
			});
			assertSame(caller, executionThread.get());
		} finally {
			releaseTask.countDown();
			if (switcher != null) switcher.join(1000);
			backend.close();
		}
	}

	private static class TestBackend extends PermissionBackend {
		TestBackend() throws PermissionBackendException {
			super(null, null);
		}

		void executeAsync(Runnable task) {
			getExecutor().execute(task);
		}

		@Override public int getSchemaVersion() { return -1; }
		@Override protected void setSchemaVersion(int version) { }
		@Override public void reload() { }
		@Override public PermissionsUserData getUserData(String name) { return null; }
		@Override public PermissionsGroupData getGroupData(String name) { return null; }
		@Override public boolean hasUser(String name) { return false; }
		@Override public boolean hasGroup(String name) { return false; }
		@Override public Collection<String> getUserIdentifiers() { return Collections.emptyList(); }
		@Override public Collection<String> getUserNames() { return Collections.emptyList(); }
		@Override public Collection<String> getGroupNames() { return Collections.emptyList(); }
		@Override public List<String> getWorldInheritance(String world) { return Collections.emptyList(); }
		@Override public Map<String, List<String>> getAllWorldInheritance() { return Collections.emptyMap(); }
		@Override public void setWorldInheritance(String world, List<String> inheritance) { }
		@Override public void writeContents(Writer writer) throws IOException { }
	}
}
