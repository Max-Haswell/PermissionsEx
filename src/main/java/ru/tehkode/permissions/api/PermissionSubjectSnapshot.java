package ru.tehkode.permissions.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Deep, immutable snapshot of a subject's currently stored permissions and parents. */
public final class PermissionSubjectSnapshot {
	private final PermissionSubjectRef subject;
	private final Map<String, List<String>> permissions;
	private final Map<String, List<String>> parents;
	private final Map<String, Map<String, String>> options;
	private final Map<PermissionContext, List<String>> contextualPermissions;

	public PermissionSubjectSnapshot(PermissionSubjectRef subject, Map<String, List<String>> permissions,
			Map<String, List<String>> parents, Map<String, Map<String, String>> options,
			Map<PermissionContext, List<String>> contextualPermissions) {
		this.subject = subject;
		this.permissions = immutableCopy(permissions);
		this.parents = immutableCopy(parents);
		Map<String, Map<String, String>> optionCopy = new LinkedHashMap<>();
		for (Map.Entry<String, Map<String, String>> entry : options.entrySet()) {
			optionCopy.put(entry.getKey(), Collections.unmodifiableMap(new LinkedHashMap<>(entry.getValue())));
		}
		this.options = Collections.unmodifiableMap(optionCopy);
		Map<PermissionContext, List<String>> contextCopy = new LinkedHashMap<>();
		for (Map.Entry<PermissionContext, List<String>> entry : contextualPermissions.entrySet()) {
			contextCopy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
		}
		this.contextualPermissions = Collections.unmodifiableMap(contextCopy);
	}

	private static Map<String, List<String>> immutableCopy(Map<String, List<String>> source) {
		Map<String, List<String>> copy = new LinkedHashMap<>();
		for (Map.Entry<String, List<String>> entry : source.entrySet()) {
			copy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
		}
		return Collections.unmodifiableMap(copy);
	}

	public PermissionSubjectRef getSubject() { return subject; }
	public Map<String, List<String>> getPermissions() { return permissions; }
	public Map<String, List<String>> getParents() { return parents; }
	public Map<String, Map<String, String>> getOptions() { return options; }
	public Map<PermissionContext, List<String>> getContextualPermissions() { return contextualPermissions; }
}
