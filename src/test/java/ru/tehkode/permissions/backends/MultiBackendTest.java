package ru.tehkode.permissions.backends;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class MultiBackendTest {
	@Test
	public void mergesWorldInheritanceInConfiguredPriorityOrder() {
		Map<String, List<String>> primary = new HashMap<>();
		primary.put("world", Collections.singletonList("primary-parent"));
		primary.put("primary-only", Collections.singletonList("parent"));

		Map<String, List<String>> secondary = new HashMap<>();
		secondary.put("world", Collections.singletonList("secondary-parent"));
		secondary.put("secondary-only", Collections.singletonList("parent"));

		Map<String, List<String>> merged = MultiBackend.mergeWorldInheritance(Arrays.asList(primary, secondary));

		assertEquals(Collections.singletonList("primary-parent"), merged.get("world"));
		assertEquals(Collections.singletonList("parent"), merged.get("primary-only"));
		assertEquals(Collections.singletonList("parent"), merged.get("secondary-only"));
		try {
			merged.put("another", Collections.<String>emptyList());
			fail("merged map must be immutable");
		} catch (UnsupportedOperationException expected) { }
	}

	@Test
	public void emptyHighPriorityInheritanceDoesNotHideLowerPriorityParents() {
		Map<String, List<String>> primary = new HashMap<>();
		primary.put("world", Collections.<String>emptyList());
		Map<String, List<String>> secondary = new HashMap<>();
		secondary.put("world", Collections.singletonList("secondary-parent"));

		assertEquals(Collections.singletonList("secondary-parent"),
				MultiBackend.mergeWorldInheritance(Arrays.asList(primary, secondary)).get("world"));
	}

	@Test
	public void selectsTheBackendThatCurrentlyProvidesWorldInheritance() {
		assertEquals(1, MultiBackend.firstWorldInheritanceProvider(Arrays.asList(
				Collections.<String>emptyList(), Collections.singletonList("parent"))));
		assertEquals(-1, MultiBackend.firstWorldInheritanceProvider(Arrays.asList(
				Collections.<String>emptyList(), Collections.<String>emptyList())));
	}

	@Test
	public void handlesNoConfiguredBackendsWithoutIndexingErrors() {
		assertEquals(Collections.emptyMap(), MultiBackend.mergeWorldInheritance(Collections.<Map<String, List<String>>>emptyList()));
	}
}
