package ru.tehkode.permissions.api;

/** Receives permission decision diagnostics. Implementations should be fast and thread-safe. */
public interface PermissionCheckListener {
	void onPermissionCheck(PermissionCheck check);
}
