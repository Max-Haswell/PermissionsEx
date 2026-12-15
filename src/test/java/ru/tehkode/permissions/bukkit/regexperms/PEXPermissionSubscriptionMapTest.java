package ru.tehkode.permissions.bukkit.regexperms;

import org.bukkit.permissions.Permissible;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PEXPermissionSubscriptionMapTest {
	@Test
	public void unwrappingPreservesWrappedAndUntouchedSubscriptions() {
		Map<Permissible, Boolean> wrappedSubscriptions = new HashMap<>();
		Map<Permissible, Boolean> untouchedSubscriptions = new HashMap<>();
		Map<String, Map<Permissible, Boolean>> original = new HashMap<>();
		original.put("wrapped.permission", wrappedSubscriptions);
		original.put("untouched.permission", untouchedSubscriptions);

		PEXPermissionSubscriptionMap injected = new PEXPermissionSubscriptionMap(null, null, original);
		injected.get("wrapped.permission"); // Cause only this entry to be wrapped by the injected map.
		Map<String, Map<Permissible, Boolean>> restored = PEXPermissionSubscriptionMap.copyUnwrappedMap(injected);

		assertSame(wrappedSubscriptions, restored.get("wrapped.permission"));
		assertSame(untouchedSubscriptions, restored.get("untouched.permission"));
	}

	@Test
	public void explicitDenialsRemainPermissionSubscriptions() {
		Permissible denied = (Permissible) Proxy.newProxyInstance(
				Permissible.class.getClassLoader(), new Class<?>[] { Permissible.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("isPermissionSet".equals(method.getName())) return Boolean.TRUE;
						if ("hasPermission".equals(method.getName())) return Boolean.FALSE;
					if (method.getReturnType() == Boolean.TYPE) return Boolean.FALSE;
					return null;
					}
				});

		assertFalse(denied.hasPermission("example.permission"));
		assertTrue(PEXPermissionSubscriptionMap.isPermissionSubscribed(denied, "example.permission"));
	}

	@Test
	public void returnsNullForNullAndNonStringKeys() {
		Map<String, Map<Permissible, Boolean>> backing = new HashMap<>();
		PEXPermissionSubscriptionMap subscriptions = new PEXPermissionSubscriptionMap(null, null, backing);

		assertNull(subscriptions.get(null));
		assertNull(subscriptions.get(new Object()));
	}
}
