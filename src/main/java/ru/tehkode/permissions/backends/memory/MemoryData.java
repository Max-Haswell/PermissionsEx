package ru.tehkode.permissions.backends.memory;

import ru.tehkode.permissions.PermissionsGroupData;
import ru.tehkode.permissions.PermissionsUserData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Data for an entity held by the non-persistent memory backend. */
public class MemoryData implements PermissionsGroupData, PermissionsUserData {
	private String name;
	private final MemoryBackend backend;
	private final boolean user;
	private boolean virtual = true;
	private final Map<String, List<String>> worldsPermissions = new HashMap<>();
	private final Map<String, Map<String, String>> worldsOptions = new HashMap<>();
	private final Map<String, List<String>> parents = new HashMap<>();

	MemoryData(String name, MemoryBackend backend, boolean user) {
		this.name = name;
		this.backend = backend;
		this.user = user;
	}

	@Override
	public synchronized List<String> getParents(String worldName) {
		List<String> result = parents.get(worldName);
		return result == null ? Collections.<String>emptyList() : result;
	}

	@Override
	public synchronized void setParents(List<String> rawParents, String worldName) {
		if (rawParents == null) {
			parents.remove(worldName);
		} else {
			parents.put(worldName, Collections.unmodifiableList(new ArrayList<>(rawParents)));
		}
		save();
	}

	@Override
	public void load() {
	}

	@Override
	public synchronized String getIdentifier() {
		return name;
	}

	@Override
	public synchronized List<String> getPermissions(String worldName) {
		List<String> result = worldsPermissions.get(worldName);
		return result == null ? Collections.<String>emptyList() : result;
	}

	@Override
	public synchronized void setPermissions(List<String> permissions, String worldName) {
		if (permissions == null) {
			worldsPermissions.remove(worldName);
		} else {
			worldsPermissions.put(worldName, Collections.unmodifiableList(new ArrayList<>(permissions)));
		}
		save();
	}

	@Override
	public synchronized Map<String, List<String>> getPermissionsMap() {
		Map<String, List<String>> result = new HashMap<>();
		for (Map.Entry<String, List<String>> entry : worldsPermissions.entrySet()) {
			result.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
		}
		return Collections.unmodifiableMap(result);
	}

	@Override
	public synchronized Set<String> getWorlds() {
		Set<String> worlds = new HashSet<>();
		addWorlds(worlds, worldsOptions.keySet());
		addWorlds(worlds, worldsPermissions.keySet());
		addWorlds(worlds, parents.keySet());
		return Collections.unmodifiableSet(worlds);
	}

	private void addWorlds(Set<String> worlds, Set<String> candidates) {
		for (String world : candidates) {
			if (world != null && !world.isEmpty()) worlds.add(world);
		}
	}

	@Override
	public synchronized String getOption(String option, String worldName) {
		Map<String, String> options = worldsOptions.get(worldName);
		return options == null ? null : options.get(option);
	}

	@Override
	public synchronized void setOption(String option, String value, String worldName) {
		Map<String, String> options = worldsOptions.get(worldName);
		if (value == null || value.isEmpty()) {
			if (options != null) {
				options.remove(option);
				if (options.isEmpty()) worldsOptions.remove(worldName);
			}
		} else {
			if (options == null) {
				options = new HashMap<>();
				worldsOptions.put(worldName, options);
			}
			options.put(option, value);
		}
		save();
	}

	@Override
	public synchronized Map<String, String> getOptions(String worldName) {
		Map<String, String> options = worldsOptions.get(worldName);
		return options == null ? Collections.<String, String>emptyMap()
				: Collections.unmodifiableMap(new HashMap<>(options));
	}

	@Override
	public synchronized Map<String, Map<String, String>> getOptionsMap() {
		Map<String, Map<String, String>> result = new HashMap<>();
		for (Map.Entry<String, Map<String, String>> entry : worldsOptions.entrySet()) {
			result.put(entry.getKey(), Collections.unmodifiableMap(new HashMap<>(entry.getValue())));
		}
		return Collections.unmodifiableMap(result);
	}

	@Override
	public synchronized boolean isVirtual() {
		return virtual;
	}

	@Override
	public synchronized void save() {
		virtual = false;
		backend.register(this, user);
	}

	@Override
	public synchronized void remove() {
		backend.remove(this, user);
		worldsPermissions.clear();
		worldsOptions.clear();
		parents.clear();
		virtual = true;
	}

	@Override
	public synchronized Map<String, List<String>> getParentsMap() {
		Map<String, List<String>> result = new HashMap<>();
		for (Map.Entry<String, List<String>> entry : parents.entrySet()) {
			result.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
		}
		return Collections.unmodifiableMap(result);
	}

	@Override
	public boolean setIdentifier(String identifier) {
		if (identifier == null || identifier.trim().isEmpty()) return false;
		return backend.rename(this, identifier);
	}

	synchronized String getNameInternal() {
		return name;
	}

	synchronized boolean isUser() {
		return user;
	}

	synchronized void setNameInternal(String name) {
		this.name = name;
	}
}
