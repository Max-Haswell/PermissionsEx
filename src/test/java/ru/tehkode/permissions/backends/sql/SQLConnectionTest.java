package ru.tehkode.permissions.backends.sql;

import org.junit.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;

public class SQLConnectionTest {
	@Test
	public void tableNamesAreTreatedAsLiteralReplacementText() {
		Matcher matcher = Pattern.compile("\\{([^}]+)\\}").matcher("SELECT * FROM {users}");
		StringBuffer query = new StringBuffer();

		while (matcher.find()) {
			SQLConnection.appendReplacement(matcher, query, "perm$\\archive");
		}
		matcher.appendTail(query);

		assertEquals("SELECT * FROM perm$\\archive", query.toString());
	}
}
