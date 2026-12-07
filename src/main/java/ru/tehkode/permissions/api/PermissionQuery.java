package ru.tehkode.permissions.api;

import ru.tehkode.permissions.PermissionEntity;
import ru.tehkode.permissions.PermissionManager;

/** Small fluent query facade over existing PEX 1.x subject operations. */
public final class PermissionQuery {
	private final PermissionManager manager;
	private final PermissionSubjectRef subject;
	private PermissionContext context = PermissionContext.empty();
	private String permission;

	public PermissionQuery(PermissionManager manager, PermissionSubjectRef subject) {
		if (manager == null || subject == null) throw new IllegalArgumentException("Manager and subject are required");
		this.manager = manager;
		this.subject = subject;
	}

	public PermissionQuery in(PermissionContext context) {
		this.context = context == null ? PermissionContext.empty() : context;
		return this;
	}

	public PermissionQuery permission(String permission) {
		this.permission = permission;
		return this;
	}

	public PermissionEntity subject() { return manager.getSubject(subject); }
	public boolean hasPermission() {
		if (permission == null) throw new IllegalStateException("Set a permission before evaluating the query");
		PermissionEntity entity = subject();
		return entity != null && entity.hasInContext(permission, context);
	}
	public PermissionSubjectSnapshot snapshot() {
		PermissionEntity entity = subject();
		return entity == null ? null : entity.snapshot();
	}
}
