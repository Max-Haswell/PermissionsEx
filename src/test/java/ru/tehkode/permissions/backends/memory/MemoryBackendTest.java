package ru.tehkode.permissions.backends.memory;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsGroupData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MemoryBackendTest {
	@Test
	public void retainsEntitiesAndOptionArgumentsInMemory() throws Exception {
		MemoryBackend backend = new MemoryBackend(null, null);
		try {
			PermissionsGroupData group = backend.getGroupData("Admins");
			assertTrue(group.isVirtual());
			group.setOption("prefix", "[A]", null);
			backend.reload();

			assertEquals("[A]", group.getOption("prefix", null));
			assertFalse(group.isVirtual());
			assertTrue(backend.hasGroup("admins"));
			assertEquals(Arrays.asList("Admins"), new ArrayList<>(backend.getGroupNames()));
		} finally {
			backend.close();
		}
	}

	@Test
	public void snapshotsInputListsAndEnumeratesDataWorlds() throws Exception {
		MemoryBackend backend = new MemoryBackend(null, null);
		try {
			PermissionsGroupData group = backend.getGroupData("staff");
			List<String> permissions = new ArrayList<>(Arrays.asList("a", "b"));
			group.setPermissions(permissions, "nether");
			permissions.clear();

			assertEquals(Arrays.asList("a", "b"), group.getPermissions("nether"));
			assertTrue(group.getWorlds().contains("nether"));
			Collection<String> names = backend.getGroupNames();
			assertTrue(names.contains("staff"));
			group.remove();
			assertFalse(backend.hasGroup("staff"));
		} finally {
			backend.close();
		}
	}
}
