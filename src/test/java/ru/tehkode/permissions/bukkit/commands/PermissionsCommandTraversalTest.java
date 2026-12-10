package ru.tehkode.permissions.bukkit.commands;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class PermissionsCommandTraversalTest {
	@Test
	public void stopsAtCyclesAndListsEachInheritedWorldOnce() {
		Map<String, List<String>> permissions = new HashMap<>();
		permissions.put("world_a", Collections.singletonList("a.use"));
		permissions.put("world_b", Collections.singletonList("b.use"));
		permissions.put("world_c", Collections.singletonList("c.use"));

		Map<String, List<String>> inheritance = new HashMap<>();
		inheritance.put("world_a", Arrays.asList("world_b", "world_c"));
		inheritance.put("world_b", Arrays.asList("world_d", "world_a"));
		inheritance.put("world_c", Collections.singletonList("world_d"));
		inheritance.put("world_d", Collections.<String>emptyList());
		permissions.put("world_d", Collections.singletonList("d.use"));

		assertEquals(Arrays.asList("a.use @world_a", "b.use @world_b", "d.use @world_d", "c.use @world_c"),
				PermissionsCommand.collectPermissionsTree(permissions, "world_a", 0, lookup(inheritance)));
	}

	@Test
	public void preservesCommonPermissionsAlongsideWorldPermissions() {
		Map<String, List<String>> permissions = new HashMap<>();
		permissions.put(null, Collections.singletonList("common.use"));
		permissions.put("world", Collections.singletonList("world.use"));

		assertEquals(Arrays.asList("world.use @world", "common.use @common"),
				PermissionsCommand.collectPermissionsTree(permissions, "world", 0,
						lookup(Collections.<String, List<String>>emptyMap())));
	}

	private static PermissionsCommand.WorldInheritanceLookup lookup(final Map<String, List<String>> inheritance) {
		return new PermissionsCommand.WorldInheritanceLookup() {
			@Override
			public List<String> getParents(String world) {
				List<String> parents = inheritance.get(world);
				return parents == null ? Collections.<String>emptyList() : parents;
			}
		};
	}
}
