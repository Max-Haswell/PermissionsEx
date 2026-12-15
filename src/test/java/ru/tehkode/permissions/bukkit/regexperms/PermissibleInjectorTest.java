package ru.tehkode.permissions.bukkit.regexperms;

import org.junit.Test;

import static org.junit.Assert.assertFalse;

public class PermissibleInjectorTest {
	@Test
	public void classPresenceInjectorSkipsUnavailableImplementationClass() {
		PermissibleInjector injector = new PermissibleInjector.ClassPresencePermissibleInjector(
				null, "permissions", false);

		assertFalse(injector.isApplicable(null));
	}
}
