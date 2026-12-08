package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class ConfigDocumentationTest {
	@Test
	public void addsDescriptionsForGeneratedConfigKeysWithoutChangingValues() throws Exception {
		String yaml = "update-check: true\n"
				+ "multiserver:\n"
				+ "  use-netevents: true\n"
				+ "permissions:\n"
				+ "  backend: file\n"
				+ "  backends:\n"
				+ "    file:\n"
				+ "      type: file\n"
				+ "      file: permissions.yml\n";

		String documented = ConfigDocumentation.addComments(yaml);

		assertTrue(documented.contains("# Проверять наличие новых стабильных версий на GitHub"));
		assertTrue(documented.contains("# Включить интеграцию с NetEvents"));
		assertTrue(documented.contains("# Имя активного backend-раздела"));
		assertTrue(documented.contains("# Тип backend для этого раздела"));
		assertTrue(documented.contains("update-check: true"));
		assertTrue(documented.contains("file: permissions.yml"));
	}
}
