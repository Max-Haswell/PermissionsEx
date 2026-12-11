package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ErrorReportTest {
	@Test
	public void gistRequestUsesBooleanPrivacyFlagAndIncludesReportContent() {
		Map<String, Object> request = ErrorReport.createGistRequest("diagnostic details");
		assertEquals(Boolean.FALSE, request.get("public"));
		assertTrue(request.get("public") instanceof Boolean);

		@SuppressWarnings("unchecked")
		Map<String, Object> files = (Map<String, Object>) request.get("files");
		@SuppressWarnings("unchecked")
		Map<String, Object> report = (Map<String, Object>) files.get("report.md");
		assertEquals("diagnostic details", report.get("content"));
	}
}
