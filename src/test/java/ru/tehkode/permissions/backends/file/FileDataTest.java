package ru.tehkode.permissions.backends.file;

import org.junit.Test;

import java.io.File;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FileDataTest {
	@Test
	public void removedEntityCanBeReusedWithoutRestoringOldData() throws Exception {
		File file = File.createTempFile("permissionsex-filedata", ".yml");
		FileConfig config = new FileConfig(file, new Object());
		try {
			FileData data = new FileData("groups", "staff", config, "inheritance");
			data.setOption("prefix", "old", null);
			data.setPermissions(Collections.singletonList("old.permission"), null);
			data.remove();

			assertTrue(data.isVirtual());
			assertNull(config.getConfigurationSection("groups/staff"));

			data.setOption("prefix", "new", null);
			assertFalse(data.isVirtual());
			assertEquals("new", config.getString("groups/staff/options/prefix"));
			assertTrue(config.getStringList("groups/staff/permissions").isEmpty());
		} finally {
			file.delete();
			new File(file.getPath() + ".tmp").delete();
			new File(file.getPath() + ".old").delete();
		}
	}
}
