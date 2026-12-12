package ru.tehkode.permissions;

import org.junit.Test;

import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PermissionGroupTest {
	@Test
	public void invalidatesCachesForUsersInDescendantGroups() {
		final CacheTrackingUser inheritedUser = new CacheTrackingUser();
		PermissionGroup group = new PermissionGroup("parent", null, null) {
			@Override
			public Set<PermissionUser> getActiveUsers() {
				return Collections.emptySet();
			}

			@Override
			public Set<PermissionUser> getActiveUsers(boolean inheritance) {
				assertTrue(inheritance);
				return Collections.<PermissionUser>singleton(inheritedUser);
			}
		};

		group.clearCache();

		assertEquals(1, inheritedUser.cacheClears);
	}

	@Test
	public void nullEmptyAndDefaultLaddersClearTheOverride() {
		assertNull(PermissionGroup.normalizeRankLadder(null));
		assertNull(PermissionGroup.normalizeRankLadder(""));
		assertNull(PermissionGroup.normalizeRankLadder("default"));
		assertNull(PermissionGroup.normalizeRankLadder("Default"));
		assertNull(PermissionGroup.normalizeRankLadder("DEFAULT"));
	}

	@Test
	public void preservesNamedLadders() {
		assertEquals("staff", PermissionGroup.normalizeRankLadder("staff"));
	}

	private static class CacheTrackingUser extends PermissionUser {
		private int cacheClears;

		private CacheTrackingUser() {
			super("inherited", null, null);
		}

		@Override
		protected void clearCache() {
			cacheClears++;
		}
	}
}
