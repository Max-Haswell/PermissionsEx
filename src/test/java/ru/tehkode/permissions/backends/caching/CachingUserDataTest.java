package ru.tehkode.permissions.backends.caching;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsUserData;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.Assert.assertFalse;

public class CachingUserDataTest {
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
