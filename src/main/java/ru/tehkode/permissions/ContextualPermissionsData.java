package ru.tehkode.permissions;

import ru.tehkode.permissions.api.PermissionContext;

import java.util.List;
import java.util.Map;

/** Optional persistence contract for permission entries scoped by arbitrary context dimensions. */
public interface ContextualPermissionsData extends PermissionsData {
	Map<PermissionContext, List<String>> getContextualPermissions();
	void setContextualPermissions(PermissionContext context, List<String> permissions);
}
