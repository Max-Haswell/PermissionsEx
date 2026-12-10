package ru.tehkode.permissions.backends.caching;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsUserData;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CachingUserDataTest {
	@Test
	public void setIdentifierFromAnExecutorCallbackDoesNotDeadlock() throws Exception {
		final ExecutorService executor = Executors.newSingleThreadExecutor();
		final CountDownLatch callbackFinished = new CountDownLatch(1);
		final AtomicReference<CachingUserData> dataRef = new AtomicReference<>();
		final AtomicReference<Throwable> failure = new AtomicReference<>();
		try {
			PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
					PermissionsUserData.class.getClassLoader(),
					new Class<?>[] {PermissionsUserData.class},
					new InvocationHandler() {
						@Override
						public Object invoke(Object proxy, Method method, Object[] args) {
							if ("getOptionsMap".equals(method.getName())) return Collections.emptyMap();
							if ("setIdentifier".equals(method.getName())) return false;
							if ("setOption".equals(method.getName())) {
								try {
									assertFalse(dataRef.get().setIdentifier("nested"));
								} catch (Throwable t) {
									failure.set(t);
								} finally {
									callbackFinished.countDown();
								}
								return null;
							}
							throw new UnsupportedOperationException(method.getName());
						}
					});
			CachingUserData data = new CachingUserData(backing, executor, new Object());
			dataRef.set(data);
			data.setOption("key", "value", null);

			assertTrue("nested synchronous operation should finish", callbackFinished.await(1, TimeUnit.SECONDS));
			if (failure.get() != null) throw new AssertionError(failure.get());
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	public void setIdentifierReturnsBackingResult() {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			PermissionsUserData backing = (PermissionsUserData) Proxy.newProxyInstance(
					PermissionsUserData.class.getClassLoader(),
					new Class<?>[] {PermissionsUserData.class},
					new InvocationHandler() {
						@Override
						public Object invoke(Object proxy, Method method, Object[] args) {
							if ("setIdentifier".equals(method.getName())) {
								return false;
							}
							throw new UnsupportedOperationException(method.getName());
						}
					});
			CachingUserData data = new CachingUserData(backing, executor, new Object());

			assertFalse(data.setIdentifier("already-exists"));
		} finally {
			executor.shutdownNow();
		}
	}
}
