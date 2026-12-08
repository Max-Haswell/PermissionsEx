package ru.tehkode.permissions.bukkit;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class GitHubReleaseCheckerTest {
	@Test
	public void comparesNumericReleaseVersions() {
		assertEquals(1, GitHubReleaseChecker.compareVersions("1.23.14", "1.23.13"));
		assertEquals(-1, GitHubReleaseChecker.compareVersions("1.24.0", "2.0.0"));
		assertEquals(0, GitHubReleaseChecker.compareVersions("1.23.13", "1.23.13.0"));
	}
}
