package ru.tehkode.permissions.bukkit;

import org.junit.Test;
import org.json.simple.JSONValue;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ErrorReportTest {
	@Test
	public void errorExecutorCanRestartAfterPluginShutdown() throws InterruptedException {
		ErrorReport.shutdown();
		final CountDownLatch completed = new CountDownLatch(1);
		try {
			assertTrue(ErrorReport.submitAsync(new Runnable() {
				@Override public void run() { completed.countDown(); }
			}));
			assertTrue("error task should run after executor restart", completed.await(5, TimeUnit.SECONDS));
		} finally {
			ErrorReport.shutdown();
		}
	}

	@Test
	public void configurationPasswordRedactionHandlesQuotedYamlKeysAndFlexibleSpacing() {
		String configuration = "permissions:\n  backends:\n    sql:\n      \"password\":  very-secret  # inline comment\n      user: readonly";

		String redacted = ErrorReport.redactConfigurationPasswords(configuration);

		assertTrue(redacted.contains("\"password\":  XXXXXXXXXX"));
		assertTrue(!redacted.contains("very-secret"));
		assertTrue(redacted.contains("user: readonly"));
	}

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

		String json = ErrorReport.serializeGistRequest("diagnostic details");
		assertTrue("GitHub Gist request must be JSON", json.startsWith("{"));
		Object parsed = JSONValue.parse(json);
		assertTrue(parsed instanceof Map);
		assertEquals(Boolean.FALSE, ((Map<?, ?>) parsed).get("public"));
	}
}
