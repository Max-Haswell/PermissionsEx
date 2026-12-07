package ru.tehkode.permissions.api;

import ru.tehkode.permissions.PermissionCheckResult;

/** Immutable explanation of one permission decision. */
public final class PermissionCheck {
	private final PermissionSubjectRef subject;
	private final String permission;
	private final PermissionContext context;
	private final PermissionCheckResult result;
	private final String matchedExpression;
	private final PermissionSubjectRef source;

	public PermissionCheck(PermissionSubjectRef subject, String permission, PermissionContext context,
			PermissionCheckResult result, String matchedExpression) {
		this(subject, permission, context, result, matchedExpression, null);
	}

	public PermissionCheck(PermissionSubjectRef subject, String permission, PermissionContext context,
			PermissionCheckResult result, String matchedExpression, PermissionSubjectRef source) {
		this.subject = subject;
		this.permission = permission;
		this.context = context;
		this.result = result;
		this.matchedExpression = matchedExpression;
		this.source = source;
	}
	public PermissionSubjectRef getSubject() { return subject; }
	public String getPermission() { return permission; }
	public PermissionContext getContext() { return context; }
	public PermissionCheckResult getResult() { return result; }
	public String getMatchedExpression() { return matchedExpression; }
	/** Subject whose local data supplied the winning expression, or null when no stored rule matched. */
	public PermissionSubjectRef getSource() { return source; }
}
