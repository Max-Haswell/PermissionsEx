package ru.tehkode.permissions.backends.memory;

import org.junit.Test;
import ru.tehkode.permissions.PermissionsGroupData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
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
			group.setOption("prefix", "", null);
			assertNull(group.getOption("prefix", null));
			assertFalse(group.isVirtual());
			assertTrue(backend.hasGroup("admins"));
			assertEquals(Arrays.asList("Admins"), new ArrayList<>(backend.getGroupNames()));
		} finally {
			backend.close();
		}
	}

	@Test
	public void renamesPersistedGroupsAndRejectsNameCollisions() throws Exception {
		MemoryBackend backend = new MemoryBackend(null, null);
		try {
			MemoryData original = (MemoryData) backend.getGroupData("old-name");
			original.setOption("prefix", "[O]", null);
			assertTrue(original.setIdentifier("NEW-NAME"));
			assertTrue(backend.hasGroup("new-name"));
			assertFalse(backend.hasGroup("old-name"));
			assertEquals("[O]", backend.getGroupData("new-name").getOption("prefix", null));

			PermissionsGroupData collision = backend.getGroupData("taken");
			collision.setOption("prefix", "[T]", null);
			assertFalse(original.setIdentifier("taken"));
			assertEquals("NEW-NAME", original.getIdentifier());
		} finally {
			backend.close();
		}
	}

	@Test
	public void missingWorldInheritanceIsEmptyForNullAndEmptyWorldNames() throws Exception {
		MemoryBackend backend = new MemoryBackend(null, null);
		try {
			assertEquals(Collections.<String>emptyList(), backend.getWorldInheritance(null));
			assertEquals(Collections.<String>emptyList(), backend.getWorldInheritance(""));
		} finally {
			backend.close();
		}
	}

	@Test
	public void nullOrEmptyWorldInheritanceClearsTheStoredParents() throws Exception {
		MemoryBackend backend = new MemoryBackend(null, null);
		try {
			backend.setWorldInheritance("world", Arrays.asList("parent"));
			backend.setWorldInheritance("world", null);
			assertEquals(Collections.<String>emptyList(), backend.getWorldInheritance("world"));
			assertFalse(backend.getAllWorldInheritance().containsKey("world"));

			backend.setWorldInheritance("world", Arrays.asList("parent"));
			backend.setWorldInheritance("world", Collections.<String>emptyList());
			assertEquals(Collections.<String>emptyList(), backend.getWorldInheritance("world"));
			assertFalse(backend.getAllWorldInheritance().containsKey("world"));
		} finally {
			backend.close();
		}
	}

	@Test
	public void backendImportReplacesDestinationWorldInheritance() throws Exception {
		MemoryBackend source = new MemoryBackend(null, null);
		MemoryBackend destination = new MemoryBackend(null, null);
		try {
			source.setWorldInheritance("world", Arrays.asList("source-parent"));
			destination.setWorldInheritance("world", Arrays.asList("stale-parent"));
			destination.setWorldInheritance("destination-only", Arrays.asList("stale-parent"));

			destination.loadFrom(source);

			assertEquals(Arrays.asList("source-parent"), destination.getWorldInheritance("world"));
			assertEquals(Collections.<String>emptyList(), destination.getWorldInheritance("destination-only"));
		} finally {
			source.close();
			destination.close();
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
