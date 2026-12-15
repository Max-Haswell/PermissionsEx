package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SuperpermsListenerTest {
	@Test
	public void translatesNonInheritableExpressionsToTheirActualPermissionNodes() {
		Map.Entry<String, Boolean> allowed = SuperpermsListener.toSuperpermsPermission("#example.permission");
		assertEquals("example.permission", allowed.getKey());
		assertEquals(Boolean.TRUE, allowed.getValue());

		Map.Entry<String, Boolean> denied = SuperpermsListener.toSuperpermsPermission("-#example.permission");
		assertEquals("example.permission", denied.getKey());
		assertEquals(Boolean.FALSE, denied.getValue());
	}

	@Test
	public void ignoresEmptyPermissionExpressions() {
		assertNull(SuperpermsListener.toSuperpermsPermission(null));
		assertNull(SuperpermsListener.toSuperpermsPermission(""));
		assertNull(SuperpermsListener.toSuperpermsPermission("-#"));
	}
}
