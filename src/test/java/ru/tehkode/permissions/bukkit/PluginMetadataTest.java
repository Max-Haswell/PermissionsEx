package ru.tehkode.permissions.bukkit;

import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.Test;

import java.io.InputStream;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PluginMetadataTest {
	@Test
	public void loadsAfterOptionalEconomyProvider() throws Exception {
		InputStream descriptor = getClass().getClassLoader().getResourceAsStream("plugin.yml");
		assertNotNull("plugin.yml must be available on the test classpath", descriptor);
		try {
			PluginDescriptionFile description = new PluginDescriptionFile(descriptor);
			assertTrue("iConomy must remain an optional soft dependency",
					description.getSoftDepend().contains("iConomy"));
			assertTrue("the existing NetEvents integration must remain optional",
					description.getSoftDepend().contains("NetEvents"));
		} finally {
			descriptor.close();
		}
	}
}
