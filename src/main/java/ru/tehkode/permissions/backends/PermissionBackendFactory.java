package ru.tehkode.permissions.backends;

import org.bukkit.configuration.ConfigurationSection;
import ru.tehkode.permissions.PermissionManager;
import ru.tehkode.permissions.exceptions.PermissionBackendException;

/** Public extension point for constructing custom permission backends without reflection. */
public interface PermissionBackendFactory {
	PermissionBackend create(PermissionManager manager, ConfigurationSection configuration) throws PermissionBackendException;
}
