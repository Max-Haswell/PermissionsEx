package ru.tehkode.permissions.backends.file;

import org.junit.Test;

import java.io.File;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class FileDataTest {
	@Test
	public void staleInheritanceReadCannotOverwriteConcurrentCacheUpdate() {
		ConcurrentMap<String, List<String>> cache = new ConcurrentHashMap<>();
		List<String> updatedParents = Arrays.asList("new-parent");
		List<String> staleRead = Arrays.asList("old-parent");
		cache.put("world", updatedParents);

		assertSame(updatedParents, FileBackend.cacheWorldInheritance(cache, "world", staleRead));
		assertEquals(Arrays.asList("new-parent"), cache.get("world"));
	}

	@Test
	public void clearingEmptyVirtualEntityDataDoesNotPersistAnEmptyRecord() throws Exception {
		File file = File.createTempFile("permissionsex-filedata", ".yml");
		FileConfig config = new FileConfig(file, new Object());
		try {
			FileData data = new FileData("users", "new-user", config, "group");
			data.setPermissions(Collections.<String>emptyList(), null);
			data.setOption("prefix", null, null);
			data.setParents(Collections.<String>emptyList(), null);
			data.setParents(Arrays.asList(null, ""), null);

			assertTrue(data.isVirtual());
			assertNull(config.getConfigurationSection("users/new-user"));

			data.setPermissions(Collections.singletonList("example.permission"), null);
			assertFalse(data.isVirtual());
			assertEquals(Collections.singletonList("example.permission"),
					config.getStringList("users/new-user/permissions"));
		} finally {
			file.delete();
			new File(file.getPath() + ".tmp").delete();
			new File(file.getPath() + ".old").delete();
		}
	}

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

			data.setOption("prefix", "", null);
			assertNull(config.getString("groups/staff/options/prefix"));
		} finally {
			file.delete();
			new File(file.getPath() + ".tmp").delete();
			new File(file.getPath() + ".old").delete();
		}
	}
}
