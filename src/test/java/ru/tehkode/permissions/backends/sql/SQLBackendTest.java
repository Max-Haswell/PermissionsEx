package ru.tehkode.permissions.backends.sql;

import org.junit.Test;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class SQLBackendTest {
	@Test
	public void contextualPermissionRenameBindsAllThreeQueryParametersInOrder() {
		assertArrayEquals(new Object[] { "new-name", "old-name", 1 },
				SQLData.contextualPermissionsRenameArguments("new-name", "old-name", 1));
	}

	@Test
	public void writingNonEmptyDataPersistsVirtualEntitiesBeforeRelatedRows() {
		assertTrue(SQLData.shouldPersistVirtualEntity(true, true));
		assertFalse(SQLData.shouldPersistVirtualEntity(false, true));
		assertFalse(SQLData.shouldPersistVirtualEntity(true, false));
	}

	@Test
	public void nullablePermissionAndParentListsNormalizeToEmptyLists() {
		assertEquals(Collections.<String>emptyList(), SQLData.<String>emptyIfNull(null));
		List<String> values = Arrays.asList("one");
		assertSame(values, SQLData.emptyIfNull(values));
	}

	@Test
	public void emptyOrInvalidParentListDoesNotRequirePersistingVirtualEntity() {
		assertFalse(SQLData.hasParentsToPersist(null));
		assertFalse(SQLData.hasParentsToPersist(Collections.<String>emptyList()));
		assertFalse(SQLData.hasParentsToPersist(Arrays.asList(null, "")));
		assertTrue(SQLData.hasParentsToPersist(Arrays.asList(null, "parent")));
	}

	@Test
	public void sqliteEntityLookupsRemainCaseInsensitive() throws Exception {
		Properties defaults = new Properties();
		Properties sqlite = new Properties();
		try (InputStream defaultQueries = getClass().getResourceAsStream("/sql/default/queries.properties");
				InputStream sqliteQueries = getClass().getResourceAsStream("/sql/sqlite/queries.properties")) {
			defaults.load(defaultQueries);
			sqlite.load(sqliteQueries);
		}
		SQLQueryCache cache = new SQLQueryCache(sqlite, new SQLQueryCache(defaults, null));
		assertTrue(cache.getQuery("entity.fetch").contains("COLLATE NOCASE"));
		assertTrue(cache.getQuery("entity.exists").contains("COLLATE NOCASE"));
	}

	@Test
	public void sqlWorldNamesExcludeGlobalAndEmptyScopes() {
		Set<String> worlds = new HashSet<>();
		SQLData.addWorldName(worlds, null);
		SQLData.addWorldName(worlds, "");
		SQLData.addWorldName(worlds, "world_nether");
		assertEquals(Collections.singleton("world_nether"), worlds);
	}

	@Test
	public void sqlBackupEscapesSpecialCharactersInStringValues() {
		String value = "O'Reilly\\path\nline" + (char) 0 + (char) 0x1a;
		assertEquals("'O\\'Reilly\\\\path\\nline\\0\\Z'", SQLBackend.quoteSqlString(value));
	}

	@Test
	public void sqliteContextMigrationPreservesNewestPermissionPrecedence() {
		String query = SQLBackend.sqliteContextMigrationCopyQuery("`target`", "`source`");
		assertTrue(query.endsWith("ORDER BY rowid ASC"));
	}

	@Test
	public void creatingPersistedEntityInvalidatesCachedEntityNames() {
		assertFalse(SQLBackend.shouldInvalidateNameCache(Collections.singleton("existing"), "new", true));
		assertTrue(SQLBackend.shouldInvalidateNameCache(Collections.singleton("existing"), "new", false));
		assertFalse(SQLBackend.shouldInvalidateNameCache(Collections.singleton("new"), "new", false));
	}

	@Test
	public void staleDatabaseReadCannotOverwriteAConcurrentInheritanceUpdate() {
		ConcurrentMap<String, List<String>> cache = new ConcurrentHashMap<>();
		List<String> updatedParents = Arrays.asList("new-parent");
		List<String> staleDatabaseRead = Arrays.asList("old-parent");
		cache.put("world", updatedParents);

		assertSame(updatedParents, SQLBackend.cacheWorldInheritance(cache, "world", staleDatabaseRead));
		assertEquals(Arrays.asList("new-parent"), cache.get("world"));
	}
}
