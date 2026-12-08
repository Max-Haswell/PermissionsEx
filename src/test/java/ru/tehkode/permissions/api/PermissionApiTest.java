package ru.tehkode.permissions.api;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class PermissionApiTest {
	@SuppressWarnings("unused")
	private boolean legacyNullWorldCallRemainsUnambiguous(ru.tehkode.permissions.PermissionEntity entity) {
		return entity.has("example.use", null);
	}

	@Test
	public void contextsAreImmutableAndMatchRequiredEntries() {
		PermissionContext active = PermissionContext.world("world_nether").with("server", "lobby")
				.with("zone.name", "cavern & deep=blue");
		assertEquals("world_nether", active.get("WORLD"));
		assertTrue(active.matches(PermissionContext.of("server", "lobby")));
		assertFalse(active.matches(PermissionContext.of("server", "survival")));
		assertEquals(active, PermissionContext.fromStorageKey(active.toStorageKey()));
		assertEquals(PermissionContext.empty(), PermissionContext.fromStorageKey(PermissionContext.empty().toStorageKey()));
		assertFalse(PermissionContext.of("region", "US").toStorageKey().equals(
				PermissionContext.of("region", "us").toStorageKey()));
		try {
			active.asMap().put("server", "survival");
			fail("context map must be immutable");
		} catch (UnsupportedOperationException expected) { }
	}

	@Test
	public void subjectReferencesCompareIdentifiersCaseInsensitively() {
		assertEquals(PermissionSubjectRef.user("Steve"), PermissionSubjectRef.user("steve"));
		assertFalse(PermissionSubjectRef.user("steve").equals(PermissionSubjectRef.group("steve")));
	}

	@Test
	public void snapshotIsDeeplyImmutable() {
		List<String> grants = new ArrayList<>();
		grants.add("example.use");
		Map<String, List<String>> permissions = new HashMap<>();
		permissions.put(null, grants);
		Map<String, List<String>> parents = new HashMap<>();
		parents.put(null, new ArrayList<String>());
		Map<String, Map<String, String>> options = new HashMap<>();
		Map<String, String> values = new HashMap<>();
		values.put("prefix", "[x]");
		options.put(null, values);
		Map<PermissionContext, List<String>> contextual = new HashMap<>();
		contextual.put(PermissionContext.of("server", "lobby"), new ArrayList<>(grants));

		PermissionSubjectSnapshot snapshot = new PermissionSubjectSnapshot(
				PermissionSubjectRef.user("Steve"), permissions, parents, options, contextual);
		grants.add("mutated");
		values.put("prefix", "changed");
		assertEquals(1, snapshot.getPermissions().get(null).size());
		assertEquals("[x]", snapshot.getOptions().get(null).get("prefix"));
		assertEquals(1, snapshot.getContextualPermissions().values().iterator().next().size());
		try {
			snapshot.getParents().get(null).add("admin");
			fail("snapshot list must be immutable");
		} catch (UnsupportedOperationException expected) { }
	}
}
