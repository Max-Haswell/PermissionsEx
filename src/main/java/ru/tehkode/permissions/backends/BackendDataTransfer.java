package ru.tehkode.permissions.backends;

import ru.tehkode.permissions.PermissionsData;
import ru.tehkode.permissions.ContextualPermissionsData;
import ru.tehkode.permissions.api.PermissionContext;
import ru.tehkode.permissions.PermissionsGroupData;
import ru.tehkode.permissions.PermissionsUserData;

import java.util.List;
import java.util.Map;

/**
 * Helper class to hold static methods relating to import/export between backends.
 * Should be refactored to be interface methods in jdk8
 */
public class BackendDataTransfer {
	private BackendDataTransfer() {
		// NO NO NO
	}

	private static void transferBase(PermissionsData from, PermissionsData to) {
		Map<PermissionContext, List<String>> contextual = from instanceof ContextualPermissionsData
				? ((ContextualPermissionsData) from).getContextualPermissions()
				: java.util.Collections.<PermissionContext, List<String>>emptyMap();
		ContextualPermissionsData contextualTarget = to instanceof ContextualPermissionsData
				? (ContextualPermissionsData) to : null;
		if (!contextual.isEmpty() && contextualTarget == null) {
			throw new IllegalStateException("Destination backend does not support contextual permissions");
		}

		// Import semantics replace the destination state for this subject. Clear destination-only
		// worlds/options/parents first so entries absent from the source are not left behind.
		for (String world : to.getPermissionsMap().keySet()) {
			to.setPermissions(java.util.Collections.<String>emptyList(), world);
		}
		for (Map.Entry<String, Map<String, String>> entry : to.getOptionsMap().entrySet()) {
			for (String option : entry.getValue().keySet()) {
				to.setOption(option, null, entry.getKey());
			}
		}
		for (String world : to.getParentsMap().keySet()) {
			to.setParents(java.util.Collections.<String>emptyList(), world);
		}

		for (Map.Entry<String, List<String>> entry : from.getPermissionsMap().entrySet()) {
			to.setPermissions(entry.getValue(), entry.getKey());
		}
		for (Map.Entry<String, Map<String, String>> entry : from.getOptionsMap().entrySet()) {
			for (Map.Entry<String, String> option : entry.getValue().entrySet()) {
				to.setOption(option.getKey(), option.getValue(), entry.getKey());
			}
		}
		for (Map.Entry<String, List<String>> entry : from.getParentsMap().entrySet()) {
			to.setParents(entry.getValue(), entry.getKey());
		}

		if (contextualTarget != null) {
			for (PermissionContext existing : contextualTarget.getContextualPermissions().keySet()) {
				contextualTarget.setContextualPermissions(existing, null);
			}
			for (Map.Entry<PermissionContext, List<String>> entry : contextual.entrySet()) {
				contextualTarget.setContextualPermissions(entry.getKey(), entry.getValue());
			}
		}
	}

	public static void transferGroup(PermissionsGroupData from, PermissionsGroupData to) {
		transferBase(from, to);
	}

	public static void transferUser(PermissionsUserData from, PermissionsUserData to) {
		transferBase(from, to);
	}
}
