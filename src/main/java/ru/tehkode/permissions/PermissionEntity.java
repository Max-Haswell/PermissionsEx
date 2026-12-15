/*
 * PermissionsEx - Permissions plugin for Bukkit
 * Copyright (C) 2011 t3hk0d3 http://www.tehkode.ru
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 */
package ru.tehkode.permissions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.permissions.Permission;
import ru.tehkode.permissions.events.PermissionEntityEvent;
import ru.tehkode.permissions.api.PermissionContext;
import ru.tehkode.permissions.api.PermissionSubjectRef;
import ru.tehkode.permissions.api.PermissionSubjectSnapshot;

/**
 * @author code
 */
public abstract class PermissionEntity {
	protected final static String NON_INHERITABLE_PREFIX = "#";
	public static enum Type {
		USER, GROUP;
	}

	protected PermissionManager manager;
	private String name;
	protected Map<String, List<String>> timedPermissions = new ConcurrentHashMap<>();
	protected Map<String, Long> timedPermissionsTime = new ConcurrentHashMap<>();
	private final ConcurrentMap<String, TimerTask> timedPermissionTasks = new ConcurrentHashMap<>();
	protected boolean debugMode = false;

	public PermissionEntity(String name, PermissionManager manager) {
		this.manager = manager;
		this.name = name;
	}

	protected abstract PermissionsData getData();

	/**
	 * Clears cache of entity or members.
	 */
	protected abstract void clearCache();

	/**
	 * This method 100% run after all constructors have been run and entity
	 * object, and entity object are completely ready to operate
	 */
	public void initialize() {
		this.debugMode = this.getOptionBoolean("debug", null, this.debugMode);
	}

	/**
	 * Return name of permission entity (User or Group)
	 * User should be equal to Player's name on the server
	 *
	 * @return name
	 */
	public String getIdentifier() {
		return this.name;
	}

	public String getName() {
		return getOwnOption("name", null, getIdentifier());
	}

	/*protected void setName(String name) {
		setOption("name", name);
	}*/

	public abstract Type getType();

	/**
	 * Return non-inherited user prefix.
	 * This means if at entity  don't have has own prefix
	 * then empty string or null would be returned
	 *
	 * @return prefix as string
	 */
	public String getOwnPrefix() {
		return this.getOwnPrefix(null);
	}

	public String getOwnPrefix(String worldName) {
		return getOwnOption("prefix", worldName);
	}

	/**
	 * Return non-inherited user suffix.
	 * This means if an entity don't has own suffix
	 * then empty string or null would be returned
	 *
	 * @return suffix as string
	 */
	public final String getOwnSuffix() {
		return this.getOwnSuffix(null);
	}

	public String getOwnSuffix(String worldName) {
		return getOwnOption("suffix", worldName);
	}

	/**
	 * Returns entity prefix
	 *
	 * @param worldName
	 * @return prefix
	 */
	public String getPrefix(String worldName) {
		String ret = new HierarchyTraverser<String>(this, worldName) {
			@Override
			protected String fetchLocal(PermissionEntity entity, String world) {
				final String ret = entity.getOwnPrefix(world);
				return ret == null || ret.isEmpty() ? null : ret;
			}
		}.traverse();
		return ret == null ? "" : ret;
	}

	/**
	 * Returns entity prefix
	 *
	 */	public String getPrefix() {
		return this.getPrefix(null);
	}


	/**
	 * Set prefix to value
	 *
	 * @param prefix new prefix
	 */
	public void setPrefix(String prefix, String worldName) {
		getData().setOption("prefix", prefix, worldName);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.INFO_CHANGED);
	}

	/**
	 * Return entity suffix
	 *
	 * @return suffix
	 */
	public String getSuffix(String worldName) {
		String ret = new HierarchyTraverser<String>(this, worldName) {
			@Override
			protected String fetchLocal(PermissionEntity entity, String world) {
				final String ret = entity.getOwnSuffix(world);
				return ret == null || ret.isEmpty() ? null : ret;
			}
		}.traverse();
		return ret == null ? "" : ret;
	}

	public String getSuffix() {
		return getSuffix(null);
	}

	/**
	 * Set suffix to value
	 *
	 * @param suffix new suffix
	 */
	public void setSuffix(String suffix, String worldName) {
		getData().setOption("suffix", suffix, worldName);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.INFO_CHANGED);
	}

	/**
	 * Checks if entity has specified permission in default world
	 *
	 * @param permission Permission to check
	 * @return true if entity has this permission otherwise false
	 */
	public boolean has(String permission) {
		return this.has(permission, firstWorldNameOrNull(Bukkit.getServer().getWorlds()));
	}

	static String firstWorldNameOrNull(List<World> worlds) {
		return worlds == null || worlds.isEmpty() ? null : worlds.get(0).getName();
	}

	/**
	 * Check if entity has specified permission in world
	 *
	 * @param permission Permission to check
	 * @param world      World to check permission in
	 * @return true if entity has this permission otherwise false
	 */
	public boolean has(String permission, String world) {
		return hasInContext(permission, PermissionContext.world(world));
	}

	/** Evaluate a permission with context-specific rules, then fall back to legacy world rules. */
	public boolean hasInContext(String permission, PermissionContext context) {
		if (context == null) context = PermissionContext.empty();
		if (permission != null && permission.isEmpty()) { // empty permission for public access :)
			if (manager.isPermissionCheckObserved()) {
				manager.notifyPermissionCheck(new ru.tehkode.permissions.api.PermissionCheck(
						new PermissionSubjectRef(getType() == Type.USER ? PermissionSubjectRef.Type.USER : PermissionSubjectRef.Type.GROUP, getIdentifier()),
						permission, context, PermissionCheckResult.TRUE, null, null));
			}
			return true;
		}
		String world = context.getWorld();
		PermissionMatch contextualMatch = findContextualMatch(permission, context);
		String expression = contextualMatch == null ? getMatchingExpression(permission, world) : contextualMatch.expression;
		boolean result = explainExpression(expression);
		if (manager.isPermissionCheckObserved()) {
			PermissionSubjectRef source = contextualMatch == null
					? findPermissionSource(permission, world, expression) : contextualMatch.source;
			manager.notifyPermissionCheck(new ru.tehkode.permissions.api.PermissionCheck(
					new PermissionSubjectRef(getType() == Type.USER ? PermissionSubjectRef.Type.USER : PermissionSubjectRef.Type.GROUP, getIdentifier()),
					permission, context, expression == null && !result ? PermissionCheckResult.UNDEFINED : PermissionCheckResult.fromBoolean(result), expression, source));
		}

		if (this.isDebug()) {
			manager.getLogger().info("User " + this.getIdentifier() + " checked for \"" + permission + "\", " + (expression == null ? "no permission found" : "\"" + expression + "\" found"));
		}

		return result;
	}

	/** Return immutable context-scoped permission entries, when supported by the backend. */
	public Map<PermissionContext, List<String>> getContextualPermissions() {
		if (!(getData() instanceof ContextualPermissionsData)) return Collections.emptyMap();
		return ((ContextualPermissionsData) getData()).getContextualPermissions();
	}

	/** Replace context-scoped permissions for an exact required context. */
	public void setContextualPermissions(PermissionContext context, List<String> permissions) {
		if (!(getData() instanceof ContextualPermissionsData)) {
			throw new UnsupportedOperationException("The configured backend does not support contextual permissions");
		}
		((ContextualPermissionsData) getData()).setContextualPermissions(context, permissions);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.PERMISSIONS_CHANGED);
	}

	/** Return a detached immutable snapshot of this subject's stored permissions and direct parents. */
	public PermissionSubjectSnapshot snapshot() {
		Map<String, List<String>> permissionCopy = new HashMap<>();
		for (Map.Entry<String, List<String>> entry : getAllPermissions().entrySet()) {
			permissionCopy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
		}
		Map<String, List<String>> parentCopy = new HashMap<>();
		for (String world : getData().getWorlds()) {
			parentCopy.put(world, new ArrayList<>(getData().getParents(world)));
		}
		parentCopy.put(null, new ArrayList<>(getData().getParents(null)));
		return new PermissionSubjectSnapshot(new PermissionSubjectRef(
				getType() == Type.USER ? PermissionSubjectRef.Type.USER : PermissionSubjectRef.Type.GROUP,
				getIdentifier()), permissionCopy, parentCopy, getData().getOptionsMap(), getContextualPermissions());
	}

	/**
	 * Return all entity permissions in specified world
	 *
	 * @param world World name
	 * @return Array of permission expressions
	 */
	public List<String> getPermissions(String world) {
		return Collections.unmodifiableList(getPermissionsInternal(world));
	}

	/**
	 * Returns own (without inheritance) permissions of group for world
	 *
	 * @param world world's world name
	 * @return Array of permissions for world
	 */	public List<String> getOwnPermissions(String world) {
		return Collections.unmodifiableList(getData().getPermissions(world));
	}

	/**
	 * Return permissions for all worlds
	 * Common permissions stored as "" (empty string) as world.
	 *
	 * @return Map with world name as key and permissions array as value
	 */
	public Map<String, List<String>> getAllPermissions() {
		Map<String, List<String>> ret = new HashMap<>(getData().getPermissionsMap());
		Map<String, List<String>> timedSnapshot = new HashMap<>();
		synchronized (timedPermissions) {
			for (Map.Entry<String, List<String>> entry : timedPermissions.entrySet()) {
				timedSnapshot.put(entry.getKey(), new ArrayList<>(entry.getValue()));
			}
		}
		for (Map.Entry<String, List<String>> timedEnt : timedSnapshot.entrySet()) {
			String worldKey = timedEnt.getKey().isEmpty() ? null : timedEnt.getKey();
			List<String> addTo = new LinkedList<>();
			addTo.addAll(timedEnt.getValue());
			List<String> permanentPerms = ret.get(worldKey);
			if (permanentPerms != null) {
				addTo.addAll(permanentPerms);
			}
			ret.put(worldKey, Collections.unmodifiableList(addTo));
		}
		return Collections.unmodifiableMap(ret);
	}

	protected List<String> getPermissionsInternal(String worldName) {
		final List<String> ret = new ArrayList<>();

		new HierarchyTraverser<Void>(this, worldName) {
			@Override
			protected Void fetchLocal(PermissionEntity entity, String world) {
				for (String perm : entity.getOwnPermissions(world)) {
					if (perm.startsWith(NON_INHERITABLE_PREFIX)
							&& !isNonInheritablePermissionVisible(entity == PermissionEntity.this,
									PermissionEntity.this.getParents(world).contains(entity))) {
						continue;
					}

					ret.add(perm);
					entity.getInheritedChildPermissions(perm, ret);
				}

				for (String perm : entity.getTimedPermissions(world)) {
					if (perm.startsWith(NON_INHERITABLE_PREFIX)
							&& !isNonInheritablePermissionVisible(entity == PermissionEntity.this,
									PermissionEntity.this.getParents(world).contains(entity))) {
						continue;
					}

					ret.add(perm);
					entity.getInheritedChildPermissions(perm, ret);
				}
				return null;
			}
		}.traverse();

		return ret;
	}

	protected void getInheritedChildPermissions(String perm, List<String> list) {
		getInheritedChildPermissions(perm, list, false);
	}

	protected void getInheritedChildPermissions(String perm, List<String> list, boolean invert) {

		if (perm.startsWith("-")) {
			invert = !invert;
			perm = perm.substring(1);
		}
		getInheritedChildPermissions(Bukkit.getPluginManager().getPermission(perm), list, invert);
	}

	protected void getInheritedChildPermissions(Permission perm, List<String> list, boolean invert) {
		if (perm == null) {
			return;
		}
		for (Map.Entry<String, Boolean> entry : perm.getChildren().entrySet()) {
			boolean has = entry.getValue() ^ invert;
			String node = (has ? "" : "-") + entry.getKey();
			if (!list.contains(node)) {
				list.add(node);
				getInheritedChildPermissions(node, list, !has);
			}
		}
	}

	/**
	 * Add permissions for specified world
	 *
	 * @param permission Permission to add
	 * @param worldName      World name to add permission to
	 */
	public void addPermission(String permission, String worldName) {
		LinkedList<String> permissions = new LinkedList<>(this.getOwnPermissions(worldName));

		removePermissionExpressions(permissions, permission);

		// add permission on the top of list
		permissions.addFirst(permission);

		this.setPermissions(permissions, worldName);
	}

	/**
	 * Add permission in common space (all worlds)
	 *
	 * @param permission Permission to add
	 */
	public void addPermission(String permission) {
		this.addPermission(permission, null);
	}

	/**
	 * Remove permission in world
	 *
	 * @param permission Permission to remove
	 * @param worldName      World name to remove permission for
	 */
	public void removePermission(String permission, String worldName) {
		removeTimedPermission(permission, worldName);
		List<String> permissions = new LinkedList<>(this.getOwnPermissions(worldName));
		removePermissionExpressions(permissions, permission);
		this.setPermissions(permissions, worldName);
	}

	/**
	 * Remove specified permission from all worlds
	 *
	 * @param permission Permission to remove
	 */
	public void removePermission(String permission) {
		for (String world : this.getAllPermissions().keySet()) {
			this.removePermission(permission, world);
		}
	}

	/**
	 * Set permissions in world
	 *
	 * @param permissions Array of permissions to set
	 * @param world       World to set permissions for
	 */
	public void setPermissions(List<String> permissions, String world) {
		getData().setPermissions(permissions, world);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.PERMISSIONS_CHANGED);
	}

	/**
	 * Set specified permissions in common space (all world)
	 *
	 * @param permission Permission to set
	 */
	public void setPermissions(List<String> permission) {
		this.setPermissions(permission, null);
	}

	/**
	 * Get option in world
	 *
	 * @param option       Name of option
	 * @param world        World to look for
	 * @param defaultValue Default value to fallback if no such option was found
	 * @return Value of option as String
	 */
	public String getOption(final String option, String world, String defaultValue) {
		String ret = new HierarchyTraverser<String>(this, world) {
			@Override
			protected String fetchLocal(PermissionEntity entity, String world) {
				return entity.getOwnOption(option, world, null);
			}
		}.traverse();

		if (ret == null) {
			ret = defaultValue;
		}

		return ret;
	}

	/**
	 * Return option
	 * Option would be looked up in common options
	 *
	 * @param option Option name
	 * @return option value or empty string if option was not found
	 */
	public String getOption(String option) {
		return this.getOption(option, null, null);
	}

	/**
	 * Return option for world
	 *
	 * @param option Option name
	 * @param world  World to look in
	 * @return option value or empty string if option was not found
	 */
	public String getOption(String option, String world) {
		return this.getOption(option, world, null);
	}

	/**
	 * Return integer value for option
	 *
	 * @param optionName
	 * @param world
	 * @param defaultValue
	 * @return option value or defaultValue if option was not found or is not integer
	 */
	public int getOptionInteger(String optionName, String world, int defaultValue) {
		try {
			return Integer.parseInt(this.getOption(optionName, world, Integer.toString(defaultValue)));
		} catch (NumberFormatException ignore) {
		}

		return defaultValue;
	}

	/**
	 * Returns double value for option
	 *
	 * @param optionName
	 * @param world
	 * @param defaultValue
	 * @return option value or defaultValue if option was not found or is not double
	 */
	public double getOptionDouble(String optionName, String world, double defaultValue) {
		String option = this.getOption(optionName, world, Double.toString(defaultValue));

		try {
			return Double.parseDouble(option);
		} catch (NumberFormatException ignore) {
		}

		return defaultValue;
	}

	/**
	 * Returns boolean value for option
	 *
	 * @param optionName
	 * @param world
	 * @param defaultValue
	 * @return option value or defaultValue if option was not found or is not boolean
	 */
	public boolean getOptionBoolean(String optionName, String world, boolean defaultValue) {
		String option = this.getOption(optionName, world, Boolean.toString(defaultValue));

		if ("false".equalsIgnoreCase(option)) {
			return false;
		} else if ("true".equalsIgnoreCase(option)) {
			return true;
		}

		return defaultValue;
	}

	/**
	 * Set specified option in world
	 *
	 * @param option Option name
	 * @param value  Value to set, null to remove
	 * @param world  World name
	 */
	public void setOption(String option, String value, String world) {
		getData().setOption(option, value, world);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.OPTIONS_CHANGED);
	}

	/**
	 * Set option for all worlds. Can be overwritten by world specific option
	 *
	 * @param option Option name
	 * @param value  Value to set, null to remove
	 */
	public void setOption(String option, String value) {
		this.setOption(option, value, null);
	}

	/**
	 * Get options in world
	 *
	 * @param world
	 * @return Option value as string Map
	 */
	public Map<String, String> getOptions(String world) {
		return getData().getOptions(world);
	}

	/**
	 * Return options for all worlds
	 * Common options stored as null (empty string) as world.
	 *
	 * @return Map with world name as key and map of options as value
	 */
	public Map<String, Map<String, String>> getAllOptions() {
		return getData().getOptionsMap();
	}

	/**
	 * Return non-inherited value of specified option for user in world
	 *
	 * @param option       option string
	 * @param world        world's name
	 * @param defaultValue default value
	 * @return option value or defaultValue if option is not set
	 */
	public String getOwnOption(String option, String world, String defaultValue) {
		String ret = getData().getOption(option, world);
		if (ret == null) {
			return defaultValue;
		}
		return ret;
	}

	/**
	 * Return non-inherited value of specified option in common space (all worlds).
	 *
	 * @param option
	 * @return option value or empty string if option is not set
	 */
	public String getOwnOption(String option) {
		return this.getOwnOption(option, null, null);
	}

	public String getOwnOption(String option, String world) {
		return this.getOwnOption(option, world, null);
	}

	public int getOwnOptionInteger(String optionName, String world, int defaultValue) {
		String option = this.getOwnOption(optionName, world, Integer.toString(defaultValue));

		try {
			return Integer.parseInt(option);
		} catch (NumberFormatException ignore) {
		}

		return defaultValue;
	}

	public boolean getOwnOptionBoolean(String optionName, String world, boolean defaultValue) {
		String option = this.getOwnOption(optionName, world, Boolean.toString(defaultValue));

		if ("false".equalsIgnoreCase(option)) {
			return false;
		} else if ("true".equalsIgnoreCase(option)) {
			return true;
		}

		return defaultValue;
	}

	public double getOwnOptionDouble(String optionName, String world, double defaultValue) {
		String option = this.getOwnOption(optionName, world, Double.toString(defaultValue));

		try {
			return Double.parseDouble(option);
		} catch (NumberFormatException ignore) {
		}

		return defaultValue;
	}

	/**
	 * Save in-memory data to storage backend
	 */
	public void save() {
		getData().save();
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.SAVED);
	}

	/**
	 * Remove entity data from backend
	 */
	public void remove() {
		getData().remove();
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.REMOVED);
	}

	/**
	 * Return state of entity
	 *
	 * @return true if entity is only in-memory
	 */
	public boolean isVirtual() {
		return getData().isVirtual();
	}

	/**
	 * Return world names where entity have permissions/options/etc
	 *
	 * @return
	 */
	public Set<String> getWorlds() {
		return getData().getWorlds();
	}

	/**
	 * Return entity timed (temporary) permission for world
	 *
	 * @param world
	 * @return Array of timed permissions in that world
	 */
	public List<String> getTimedPermissions(String world) {
		if (world == null) {
			world = "";
		}
		synchronized (timedPermissions) {
			List<String> permissions = timedPermissions.get(world);
			return permissions == null ? Collections.<String>emptyList()
					: Collections.unmodifiableList(new ArrayList<>(permissions));
		}
	}

	static String timedPermissionKey(String world, String permission) {
		return world.length() + ":" + world + permission.toLowerCase(Locale.ROOT);
	}

	static boolean removeTimedPermissionName(List<String> permissions, String permission) {
		return removePermissionExpressions(permissions, permission);
	}

	static boolean removePermissionExpressions(List<String> permissions, String permission) {
		boolean removed = false;
		for (Iterator<String> iterator = permissions.iterator(); iterator.hasNext();) {
			String candidate = iterator.next();
			if (candidate == null ? permission == null : candidate.equalsIgnoreCase(permission)) {
				iterator.remove();
				removed = true;
			}
		}
		return removed;
	}

	/**
	 * Returns remaining lifetime of specified permission in world
	 *
	 * @param permission Name of permission
	 * @param world
	 * @return remaining lifetime in seconds of timed permission. 0 if permission is transient
	 */
	public int getTimedPermissionLifetime(String permission, String world) {
		String key = timedPermissionKey(world == null ? "" : world, permission);
		synchronized (timedPermissions) {
			return remainingTimedPermissionLifetime(timedPermissionsTime.get(key), System.currentTimeMillis() / 1000L);
		}
	}

	static int remainingTimedPermissionLifetime(Long expiresAt, long now) {
		if (expiresAt == null || expiresAt <= now) return 0;
		return (int) (expiresAt - now);
	}

	/**
	 * Adds timed permission to specified world in seconds
	 *
	 * @param permission
	 * @param world
	 * @param lifeTime   Lifetime of permission in seconds. 0 for transient permission (world disappear only after server reload)
	 */
	public void addTimedPermission(final String permission, String world, int lifeTime) {
		final String finalWorld = world == null ? "" : world;
		final String key = timedPermissionKey(finalWorld, permission);
		synchronized (timedPermissions) {
			TimerTask previousTask = timedPermissionTasks.remove(key);
			if (previousTask != null) previousTask.cancel();
			timedPermissionsTime.remove(key);

			List<String> permissions = timedPermissions.get(finalWorld);
			if (permissions == null) {
				permissions = new LinkedList<>();
				timedPermissions.put(finalWorld, permissions);
			}
			removeTimedPermissionName(permissions, permission);
			permissions.add(permission);

			if (lifeTime > 0) {
				final TimerTask task = new TimerTask() {
					@Override
					public void run() {
						boolean removed = false;
						synchronized (timedPermissions) {
							if (timedPermissionTasks.remove(key, this)) {
								removed = true;
								timedPermissionsTime.remove(key);
								List<String> current = timedPermissions.get(finalWorld);
								if (current != null) {
									removed |= removeTimedPermissionName(current, permission);
									if (current.isEmpty()) timedPermissions.remove(finalWorld);
								}
							}
						}
						if (removed) {
							clearCache();
						callEvent(PermissionEntityEvent.Action.PERMISSIONS_CHANGED);
						}
					}
				};
				timedPermissionTasks.put(key, task);
				timedPermissionsTime.put(key, (System.currentTimeMillis() / 1000L) + lifeTime);
				manager.registerTask(task, lifeTime);
			}
		}

		clearCache();
		this.callEvent(PermissionEntityEvent.Action.PERMISSIONS_CHANGED);
	}

	/**
	 * Removes specified timed permission for world
	 *
	 * @param permission
	 * @param world
	 */
	public void removeTimedPermission(String permission, String world) {
		String normalizedWorld = world == null ? "" : world;
		String key = timedPermissionKey(normalizedWorld, permission);
		boolean removed;
		synchronized (timedPermissions) {
			TimerTask task = timedPermissionTasks.remove(key);
			if (task != null) task.cancel();
			removed = timedPermissionsTime.remove(key) != null || task != null;
			List<String> permissions = timedPermissions.get(normalizedWorld);
			if (permissions != null) {
				removed |= removeTimedPermissionName(permissions, permission);
				if (permissions.isEmpty()) timedPermissions.remove(normalizedWorld);
			}
		}
		if (!removed) return;

		clearCache();
		this.callEvent(PermissionEntityEvent.Action.PERMISSIONS_CHANGED);
	}

	protected void callEvent(PermissionEntityEvent event) {
		manager.callEvent(event);
	}

	protected void callEvent(PermissionEntityEvent.Action action) {
		this.callEvent(new PermissionEntityEvent(manager.getServerUUID(), this, action));
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == null) {
			return false;
		}
		if (!getClass().equals(obj.getClass())) {
			return false;
		}

		if (this == obj) {
			return true;
		}

		final PermissionEntity other = (PermissionEntity) obj;
		return this.name.equals(other.name);
	}

	@Override
	public int hashCode() {
		int hash = 7;
		hash = 89 * hash + (this.name != null ? this.name.hashCode() : 0);
		return hash;
	}

	@Override
	public String toString() {
		return this.getClass().getSimpleName() + "(ident=" + this.getIdentifier() +  ",name=" + getName() + ")";
	}

	public String getMatchingExpression(String permission, String world) {
		return this.getMatchingExpression(this.getPermissions(world), permission);
	}

	public String getMatchingExpression(List<String> permissions, String permission) {
		for (String expression : permissions) {
			if (isMatches(expression, permission, true)) {
				return expression;
			}
		}

		return null;
	}

	static boolean isNonInheritablePermissionVisible(boolean belongsToSubject, boolean isDirectParent) {
		return belongsToSubject || isDirectParent;
	}

	static boolean isContextScopeApplicableInWorld(PermissionContext scope, String world) {
		String scopedWorld = scope.getWorld();
		return scopedWorld == null || scopedWorld.equals(world);
	}

	private static final class PermissionMatch {
		private final String expression;
		private final PermissionSubjectRef source;
		private PermissionMatch(String expression, PermissionSubjectRef source) {
			this.expression = expression;
			this.source = source;
		}
	}

	/** Context-specific entries have precedence over the legacy world-only data. */
	private PermissionMatch findContextualMatch(final String permission, final PermissionContext context) {
		return new HierarchyTraverser<PermissionMatch>(this, context.getWorld()) {
			@Override
			protected PermissionMatch fetchLocal(PermissionEntity entity, String localWorld) {
				if (!(entity.getData() instanceof ContextualPermissionsData)) return null;
				Map<PermissionContext, List<String>> stored = ((ContextualPermissionsData) entity.getData()).getContextualPermissions();
				List<Map.Entry<PermissionContext, List<String>>> matching = new ArrayList<>();
				PermissionContext localContext = context.without("world");
				if (localWorld != null) localContext = localContext.with("world", localWorld);
				for (Map.Entry<PermissionContext, List<String>> entry : stored.entrySet()) {
					if (!isContextScopeApplicableInWorld(entry.getKey(), localWorld)) continue;
					if (localContext.matches(entry.getKey())) matching.add(entry);
				}
				Collections.sort(matching, new Comparator<Map.Entry<PermissionContext, List<String>>>() {
					@Override public int compare(Map.Entry<PermissionContext, List<String>> left,
							Map.Entry<PermissionContext, List<String>> right) {
						int specificity = right.getKey().asMap().size() - left.getKey().asMap().size();
						return specificity != 0 ? specificity : left.getKey().toStorageKey().compareTo(right.getKey().toStorageKey());
					}
				});
				for (Map.Entry<PermissionContext, List<String>> entry : matching) {
					for (String expression : entry.getValue()) {
						if (expression.startsWith(NON_INHERITABLE_PREFIX)
								&& !isNonInheritablePermissionVisible(entity == PermissionEntity.this,
										PermissionEntity.this.getParents(localWorld).contains(entity))) continue;
						List<String> expanded = new ArrayList<>();
						expanded.add(expression);
						entity.getInheritedChildPermissions(expression, expanded);
						for (String candidate : expanded) {
							if (isMatches(candidate, permission, true)) {
								return new PermissionMatch(candidate, new PermissionSubjectRef(entity.getType() == Type.USER
										? PermissionSubjectRef.Type.USER : PermissionSubjectRef.Type.GROUP, entity.getIdentifier()));
							}
						}
					}
				}
				return null;
			}
		}.traverse();
	}

	/** Finds the entity that contributed the expression selected by the normal permission traversal. */
	private PermissionSubjectRef findPermissionSource(final String permission, final String world, final String selectedExpression) {
		if (selectedExpression == null) return null;
		return new HierarchyTraverser<PermissionSubjectRef>(this, world) {
			@Override
			protected PermissionSubjectRef fetchLocal(PermissionEntity entity, String localWorld) {
				List<String> expressions = new ArrayList<>();
				expressions.addAll(entity.getOwnPermissions(localWorld));
				expressions.addAll(entity.getTimedPermissions(localWorld));
				for (String expression : expressions) {
					if (expression.startsWith(NON_INHERITABLE_PREFIX)
							&& !isNonInheritablePermissionVisible(entity == PermissionEntity.this,
									PermissionEntity.this.getParents(localWorld).contains(entity))) {
						continue;
					}
					List<String> expanded = new ArrayList<>();
					expanded.add(expression);
					entity.getInheritedChildPermissions(expression, expanded);
					for (String candidate : expanded) {
						if (selectedExpression.equals(candidate) && isMatches(candidate, permission, true)) {
							return new PermissionSubjectRef(entity.getType() == Type.USER
									? PermissionSubjectRef.Type.USER : PermissionSubjectRef.Type.GROUP, entity.getIdentifier());
						}
					}
				}
				return null;
			}
		}.traverse();
	}

	/**
	 * Checks if specified permission matches specified permission expression
	 *
	 * @param expression       permission expression - what user have in his permissions list (permission.nodes.*)
	 * @param permission       permission which are checking for (permission.node.some.subnode)
	 * @param additionalChecks check for parent node matching
	 * @return
	 */
	public boolean isMatches(String expression, String permission, boolean additionalChecks) {
		return this.manager.getPermissionMatcher().isMatches(expression, permission);
	}

	public boolean explainExpression(String expression) {
		if (expression == null || expression.isEmpty()) {
			return false;
		}

		return !expression.startsWith("-"); // If expression have - (minus) before then that mean expression are negative
	}

	public boolean isDebug() {
		return this.debugMode || this.manager.isDebug();
	}

	public void setDebug(boolean debug) {
		this.debugMode = debug;
	}

	// -- Inheritance -- //
	public List<PermissionGroup> getOwnParents(String world) {
		List<PermissionGroup> ret = new ArrayList<>();
		for (String group : getOwnParentIdentifiers(world)) {
			PermissionGroup parent = manager.getGroup(group);
			if (parent != null && !parent.isVirtual()) ret.add(parent);
		}
		Collections.sort(ret);
		return Collections.unmodifiableList(ret);
	}

	public List<PermissionGroup> getOwnParents() {
		return getOwnParents(null);
	}

	public List<String> getOwnParentIdentifiers(String world) {
		return Collections.unmodifiableList(getData().getParents(world));
	}

	public List<String> getOwnParentIdentifiers() {
		return getOwnParentIdentifiers(null);
	}

	public final List<PermissionGroup> getParents(String world) {
		return Collections.unmodifiableList(getParentsInternal(world));
	}

	public final List<PermissionGroup> getParents() {
		return getParents(null);
	}

	protected List<PermissionGroup> getParentsInternal(String world) {
		final List<PermissionGroup> ret = new ArrayList<>();
		new HierarchyTraverser<Void>(this, world, false) { // Must not traverse inheritance or bad things happen :)
			@Override
			protected Void fetchLocal(PermissionEntity entity, String world) {
				for (String groupName : entity.getOwnParentIdentifiers(world)) {
					if (groupName == null || groupName.trim().isEmpty()
							|| (PermissionEntity.this instanceof PermissionGroup && groupName.equalsIgnoreCase(getIdentifier()))) {
						continue;
					}

					PermissionGroup group = manager.getGroup(groupName);
					if (group != null && !group.isVirtual() && !ret.contains(group)) {
						ret.add(group);
					}
				}
				return null;
			}
		}.traverse();
		Collections.sort(ret);
		return ret;
	}

	public List<String> getParentIdentifiers(String world) {
		List<String> ret = new LinkedList<>();
		for (PermissionGroup group : getParentsInternal(world)) {
			ret.add(group.getIdentifier());
		}

		return Collections.unmodifiableList(ret);
	}

	/**
	 * Return names of parent groups in global scope
	 * @return Names of parent groups in unmodifiable list
	 */
	public List<String> getParentIdentifiers() {
		return getParentIdentifiers(null);
	}

	public Map<String, List<PermissionGroup>> getAllParents() {
		Map<String, List<PermissionGroup>> allGroups = new HashMap<>();

		for (String worldName : this.getWorlds()) {
			allGroups.put(worldName, this.getWorldParents(worldName));
		}
		allGroups.put(null, this.getWorldParents(null));

		return Collections.unmodifiableMap(allGroups);
	}

	protected List<PermissionGroup> getWorldParents(String worldName) {
		List<PermissionGroup> groups = new LinkedList<>();
		for (String groupName : getData().getParents(worldName)) {
			if (groupName == null || groupName.trim().isEmpty() || (this instanceof PermissionGroup && groupName.equalsIgnoreCase(this.getIdentifier()))) {
				continue;
			}

			PermissionGroup group = this.manager.getGroup(groupName);
			if (group != null && !group.isVirtual() && !groups.contains(group)) {
				groups.add(group);
			}
		}

		Collections.sort(groups);
		return Collections.unmodifiableList(groups);
	}

	public void setParents(List<PermissionGroup> parents, String world) {
		if (parents == null) parents = Collections.emptyList();
		List<String> parentNames = new LinkedList<>();
		for (PermissionGroup group : parents) {
			parentNames.add(group.getIdentifier());
		}
		setParentsIdentifier(parentNames, world);
	}

	/**
	 * Set parents for entity in global namespace
	 * @param parents
	 */
	public void setParents(List<PermissionGroup> parents) {
		setParents(parents, null);
	}

	public void setParentsIdentifier(List<String> parentNames, String world) {
		if (parentNames == null) parentNames = Collections.emptyList();
		getData().setParents(parentNames, world);
		clearCache();
		this.callEvent(PermissionEntityEvent.Action.INHERITANCE_CHANGED);
	}

	public void setParentsIdentifier(List<String> parentNames) {
		setParentsIdentifier(parentNames, null);
	}
}
