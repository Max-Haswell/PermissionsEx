package ru.tehkode.permissions.api;

import ru.tehkode.permissions.PermissionEntity;
import ru.tehkode.permissions.PermissionManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Fluent query over known users and groups, evaluated against the current backend state. */
public final class PermissionSubjectsQuery {
	private final PermissionManager manager;
	private PermissionSubjectRef.Type type;
	private String identifierFragment;
	private String permission;
	private PermissionContext context = PermissionContext.empty();

	public PermissionSubjectsQuery(PermissionManager manager) {
		if (manager == null) throw new IllegalArgumentException("Manager is required");
		this.manager = manager;
	}

	public PermissionSubjectsQuery users() { type = PermissionSubjectRef.Type.USER; return this; }
	public PermissionSubjectsQuery groups() { type = PermissionSubjectRef.Type.GROUP; return this; }
	public PermissionSubjectsQuery withIdentifierContaining(String fragment) {
		identifierFragment = fragment == null ? null : fragment.toLowerCase(Locale.ENGLISH);
		return this;
	}
	public PermissionSubjectsQuery in(PermissionContext context) {
		this.context = context == null ? PermissionContext.empty() : context;
		return this;
	}
	public PermissionSubjectsQuery havingPermission(String permission) {
		if (permission == null) throw new IllegalArgumentException("Permission is required");
		this.permission = permission;
		return this;
	}
	public PermissionSubjectsQuery havingPermission(String permission, PermissionContext context) {
		return in(context).havingPermission(permission);
	}

	public List<PermissionSubjectRef> list() {
		List<PermissionSubjectRef> result = new ArrayList<>();
		if (type != PermissionSubjectRef.Type.GROUP) {
			for (String identifier : manager.getUserIdentifiers()) addIfMatched(result, PermissionSubjectRef.user(identifier));
		}
		if (type != PermissionSubjectRef.Type.USER) {
			for (String identifier : manager.getGroupNames()) addIfMatched(result, PermissionSubjectRef.group(identifier));
		}
		return Collections.unmodifiableList(result);
	}

	private void addIfMatched(List<PermissionSubjectRef> result, PermissionSubjectRef subject) {
		if (identifierFragment != null && !subject.getIdentifier().toLowerCase(Locale.ENGLISH).contains(identifierFragment)) return;
		if (permission != null) {
			PermissionEntity entity = manager.getSubject(subject);
			if (entity == null || !entity.hasInContext(permission, context)) return;
		}
		result.add(subject);
	}

	public int count() { return list().size(); }
	public PermissionSubjectRef first() {
		List<PermissionSubjectRef> matches = list();
		return matches.isEmpty() ? null : matches.get(0);
	}
	public List<PermissionSubjectSnapshot> snapshots() {
		List<PermissionSubjectSnapshot> result = new ArrayList<>();
		for (PermissionSubjectRef subject : list()) {
			PermissionSubjectSnapshot snapshot = manager.getSubjectSnapshot(subject);
			if (snapshot != null) result.add(snapshot);
		}
		return Collections.unmodifiableList(result);
	}
}
