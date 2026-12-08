package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GitHubReleaseCheckerTest {
	@Test
	public void comparesNumericReleaseVersions() {
		assertEquals(1, GitHubReleaseChecker.compareVersions("1.23.14", "1.23.13"));
		assertEquals(-1, GitHubReleaseChecker.compareVersions("1.24.0", "2.0.0"));
		assertEquals(0, GitHubReleaseChecker.compareVersions("1.23.13", "1.23.13.0"));
	}

	@Test
	public void selectsRussianOnlyForRussianHaswellCoreLanguage() {
		assertTrue(GitHubReleaseChecker.isRussianLanguage("ru"));
		assertTrue(GitHubReleaseChecker.isRussianLanguage(" RU "));
		assertFalse(GitHubReleaseChecker.isRussianLanguage("en"));
		assertFalse(GitHubReleaseChecker.isRussianLanguage(null));
		assertFalse(GitHubReleaseChecker.isRussianLanguage(""));
	}

	@Test
	public void consoleMessageUsesOnePrefixFromThePluginLoggerAndReleasePageLabel() {
		String releaseTag = "https://github.com/Max-Haswell/PermissionsEx/releases/tag/STABLE-1.23.31";
		String message = GitHubReleaseChecker.formatConsoleMessage("1.23.31", releaseTag, false);

		assertEquals("Update 1.23.31 is available. Download: "
				+ "[https://github.com/Max-Haswell/PermissionsEx/releases](" + releaseTag + ")", message);
		assertFalse(message.contains("[PermissionsEx]"));
	}

	@Test
	public void consoleMessageIsRussianWhenRequested() {
		String message = GitHubReleaseChecker.formatConsoleMessage("1.23.31",
				"https://github.com/Max-Haswell/PermissionsEx/releases/tag/STABLE-1.23.31", true);
		assertTrue(message.startsWith("Доступно обновление 1.23.31."));
	}
}
