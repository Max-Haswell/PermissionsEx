package ru.tehkode.permissions.bukkit.regexperms;

import org.junit.Test;
import ru.tehkode.permissions.PermissionCheckResult;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PermissiblePEXTest {
	@Test
	public void stalePermissionResultsAreNotReadOrCachedAfterRecalculation() {
		Map<String, PermissionCheckResult> cache = new HashMap<>();
		cache.put("example.permission", PermissionCheckResult.TRUE);

		assertNull(PermissiblePEX.cachedResultForGeneration(cache, "example.permission", 3L, 4L));
		PermissiblePEX.cacheResultForGeneration(cache, "example.permission", PermissionCheckResult.FALSE, 3L, 4L);
		assertEquals(PermissionCheckResult.TRUE, cache.get("example.permission"));

		PermissiblePEX.cacheResultForGeneration(cache, "example.permission", PermissionCheckResult.FALSE, 4L, 4L);
		assertEquals(PermissionCheckResult.FALSE, cache.get("example.permission"));
	}
}
