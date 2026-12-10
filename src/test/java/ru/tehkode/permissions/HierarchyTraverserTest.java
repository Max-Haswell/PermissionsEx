package ru.tehkode.permissions;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedList;

import static org.junit.Assert.assertEquals;

public class HierarchyTraverserTest {
	@Test
	public void visitsWorldInheritanceDepthFirstInConfiguredPriorityOrder() {
		Deque<String> worlds = new LinkedList<>(Arrays.asList("sibling"));

		HierarchyTraverser.addWorldInheritanceParentsFirst(worlds, Arrays.asList("first-parent", "second-parent"));

		assertEquals(Arrays.asList("first-parent", "second-parent", "sibling"), new ArrayList<>(worlds));
	}
}
