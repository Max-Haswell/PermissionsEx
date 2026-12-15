package ru.tehkode.permissions.backends.sql;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SQLQueryCacheTest {
	@Test
	public void loadingQueriesClosesTheOwnedInputStream() throws Exception {
		final boolean[] closed = { false };
		ByteArrayInputStream input = new ByteArrayInputStream("query.test=SELECT 1".getBytes("UTF-8")) {
			@Override
			public void close() throws IOException {
				closed[0] = true;
				super.close();
			}
		};

		SQLQueryCache cache = new SQLQueryCache(input, null);

		assertTrue(closed[0]);
		assertEquals("SELECT 1", cache.getQuery("query.test"));
	}
}
