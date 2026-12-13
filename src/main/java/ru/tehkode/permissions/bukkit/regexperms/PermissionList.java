package ru.tehkode.permissions.bukkit.regexperms;

import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginManager;
import ru.tehkode.utils.FieldReplacer;

import java.util.AbstractMap;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author zml2008
 */
public class PermissionList extends HashMap<String, Permission> {
	private static FieldReplacer<PluginManager, Map> INJECTOR;

	private static final Map<Class<?>, FieldReplacer<Permission, Map>> CHILDREN_MAPS = new HashMap<>();
	private final PluginManager manager;
	/**
	 * key = child permission; value = (parent permission, value parent gives child)
	 */
	private final Map<String, Set<Map.Entry<String, Boolean>>> childParentMapping = new HashMap<>();

	public PermissionList() {
		this(Collections.<String, Permission>emptyMap(), null);
	}

	public PermissionList(Map<? extends String, ? extends Permission> existing) {
		this(existing, null);
	}

	private PermissionList(Map<? extends String, ? extends Permission> existing, PluginManager manager) {
		super(existing);
		this.manager = manager;
		for (Permission permission : values()) {
			registerPermission(permission);
		}
	}

	private FieldReplacer<Permission, Map> getFieldReplacer(Permission perm) {
		synchronized (CHILDREN_MAPS) {
			FieldReplacer<Permission, Map> ret = CHILDREN_MAPS.get(perm.getClass());
			if (ret == null) {
				ret = new FieldReplacer<>(perm.getClass(), "children", Map.class);
				CHILDREN_MAPS.put(perm.getClass(), ret);
			}
			return ret;
		}
	}

	private String normalize(String permission) {
		return permission.toLowerCase(Locale.ENGLISH);
	}

	private void addParentMapping(String child, String parent, Boolean value) {
		synchronized (childParentMapping) {
			String key = normalize(child);
			Set<Map.Entry<String, Boolean>> parents = childParentMapping.get(key);
			if (parents == null) {
				parents = new HashSet<>();
				childParentMapping.put(key, parents);
			}
			parents.add(new AbstractMap.SimpleImmutableEntry<>(parent, value));
		}
	}

	private void removeParentMapping(String child, String parent) {
		synchronized (childParentMapping) {
			String key = normalize(child);
			Set<Map.Entry<String, Boolean>> parents = childParentMapping.get(key);
			if (parents == null) {
				return;
			}
			for (Iterator<Map.Entry<String, Boolean>> it = parents.iterator(); it.hasNext();) {
				if (it.next().getKey().equals(parent)) {
					it.remove();
				}
			}
			if (parents.isEmpty()) {
				childParentMapping.remove(key);
			}
		}
	}

	private void removeAllChildren(String parent) {
		synchronized (childParentMapping) {
			for (Iterator<Map.Entry<String, Set<Map.Entry<String, Boolean>>>> outer = childParentMapping.entrySet().iterator(); outer.hasNext();) {
				Map.Entry<String, Set<Map.Entry<String, Boolean>>> childEntry = outer.next();
				Set<Map.Entry<String, Boolean>> parents = childEntry.getValue();
				for (Iterator<Map.Entry<String, Boolean>> inner = parents.iterator(); inner.hasNext();) {
					if (inner.next().getKey().equals(parent)) {
						inner.remove();
					}
				}
				if (parents.isEmpty()) {
					outer.remove();
				}
			}
		}
	}

	private class NotifyingChildrenMap extends LinkedHashMap<String, Boolean> {
		private final Permission perm;

		public NotifyingChildrenMap(Permission perm) {
			super(perm.getChildren());
			this.perm = perm;
		}

		@Override
		public Boolean remove(Object child) {
			removeParentMapping(String.valueOf(child), perm.getName());
			return super.remove(child);
		}

		@Override
		public Boolean put(String child, Boolean value) {
			removeParentMapping(child, perm.getName());
			addParentMapping(child, perm.getName(), value);
			return super.put(child, value);
		}

		@Override
		public void putAll(Map<? extends String, ? extends Boolean> children) {
			for (Map.Entry<? extends String, ? extends Boolean> child : children.entrySet()) {
				put(child.getKey(), child.getValue());
			}
		}

		@Override
		public void clear() {
			removeAllChildren(perm.getName());
			super.clear();
		}
	}

	public static PermissionList inject(PluginManager manager) {
		if (INJECTOR == null) {
			INJECTOR = new FieldReplacer<>(manager.getClass(), "permissions", Map.class);
		}
		Map existing = INJECTOR.get(manager);
		@SuppressWarnings("unchecked")
		PermissionList list = new PermissionList(existing, manager);
		INJECTOR.set(manager, list);
		return list;
	}

	/** Restore a plain permission map when this list is still installed in Bukkit. */
	public void uninject() {
		if (manager == null || INJECTOR == null) {
			return;
		}
		boolean stillInstalled = INJECTOR.get(manager) == this;
		Map<String, Permission> restored = stillInstalled ? new HashMap<>(this) : null;
		for (Permission permission : values()) {
			detachPermission(permission);
		}
		if (stillInstalled) {
			INJECTOR.set(manager, restored);
		}
	}

	private void detachPermission(Permission permission) {
		getFieldReplacer(permission).set(permission, new LinkedHashMap<>(permission.getChildren()));
	}

	private void registerPermission(Permission permission) {
		for (Map.Entry<String, Boolean> child : permission.getChildren().entrySet()) {
			addParentMapping(child.getKey(), permission.getName(), child.getValue());
		}
		FieldReplacer<Permission, Map> replacer = getFieldReplacer(permission);
		replacer.set(permission, new NotifyingChildrenMap(permission));
	}

	@Override
	public Permission put(String key, Permission permission) {
		Permission previous = super.get(key);
		if (previous != null) {
			removeAllChildren(previous.getName());
			detachPermission(previous);
		}
		registerPermission(permission);
		return super.put(key, permission);
	}

	@Override
	public void putAll(Map<? extends String, ? extends Permission> permissions) {
		for (Map.Entry<? extends String, ? extends Permission> entry : permissions.entrySet()) {
			put(entry.getKey(), entry.getValue());
		}
	}

	@Override
	public Permission remove(Object key) {
		Permission removed = super.remove(key);
		if (removed != null) {
			removeAllChildren(removed.getName());
			detachPermission(removed);
		}
		return removed;
	}

	@Override
	public void clear() {
		for (Permission permission : values()) {
			detachPermission(permission);
		}
		synchronized (childParentMapping) {
			childParentMapping.clear();
		}
		super.clear();
	}

	public Collection<Map.Entry<String, Boolean>> getParents(String permission) {
		synchronized (childParentMapping) {
			Set<Map.Entry<String, Boolean>> parents = childParentMapping.get(normalize(permission));
			if (parents == null || parents.isEmpty()) {
				return Collections.emptySet();
			}
			return Collections.unmodifiableSet(new HashSet<>(parents));
		}
	}
}
