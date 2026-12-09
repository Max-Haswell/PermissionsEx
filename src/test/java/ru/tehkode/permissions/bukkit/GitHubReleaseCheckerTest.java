package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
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
	public void formatsTwoRussianConsoleLinesWithCurrentAndLatestVersions() {
		assertArrayEquals(new String[] {
				"Доступна новая версия PermissionsEx: v1.23.40 (у вас v1.23.39).",
				"Скачать: [https://github.com/Max-Haswell/PermissionsEx/releases](https://github.com/Max-Haswell/PermissionsEx/releases)"
		}, GitHubReleaseChecker.formatConsoleMessages("v1.23.40", "1.23.39", true));
	}

	@Test
	public void formatsTwoEnglishConsoleLinesWithCurrentAndLatestVersions() {
		assertArrayEquals(new String[] {
				"A new version of PermissionsEx is available: v1.23.40 (you have v1.23.39).",
				"Download: [https://github.com/Max-Haswell/PermissionsEx/releases](https://github.com/Max-Haswell/PermissionsEx/releases)"
		}, GitHubReleaseChecker.formatConsoleMessages("1.23.40", "v1.23.39", false));
	}
}
