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
package ru.tehkode.permissions.backends.memory;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.configuration.ConfigurationSection;
import ru.tehkode.permissions.PermissionManager;
import ru.tehkode.permissions.PermissionsGroupData;
import ru.tehkode.permissions.PermissionsUserData;
import ru.tehkode.permissions.backends.PermissionBackend;
import ru.tehkode.permissions.exceptions.PermissionBackendException;

/** In-memory backend: changes live for the process lifetime and are never persisted. */
public class MemoryBackend extends PermissionBackend {
	private final ConcurrentMap<String, MemoryData> users = new ConcurrentHashMap<>();
	private final ConcurrentMap<String, MemoryData> groups = new ConcurrentHashMap<>();
	private final ConcurrentMap<String, List<String>> worldInheritance = new ConcurrentHashMap<>();

	public MemoryBackend(PermissionManager manager, ConfigurationSection config) throws PermissionBackendException {
		super(manager, config);
	}

	@Override
	public int getSchemaVersion() {
		return -1;
	}

	@Override
	protected void setSchemaVersion(int version) {
	}

	@Override
	public void reload() throws PermissionBackendException {
		// There is no external source to reload; retain process-local data.
	}

	@Override
	public PermissionsUserData getUserData(String userName) {
		return getOrCreate(users, userName, true);
	}

	@Override
	public PermissionsGroupData getGroupData(String groupName) {
		return getOrCreate(groups, groupName, false);
	}

	private MemoryData getOrCreate(ConcurrentMap<String, MemoryData> entities, String identifier, boolean user) {
		String key = normalize(identifier);
		MemoryData data = entities.get(key);
		if (data != null) return data;
		MemoryData newData = new MemoryData(identifier, this, user);
		MemoryData oldData = entities.putIfAbsent(key, newData);
		return oldData == null ? newData : oldData;
	}

	private String normalize(String identifier) {
		if (identifier == null) throw new IllegalArgumentException("Entity identifier must not be null");
		return identifier.toLowerCase(Locale.ROOT);
	}

	void register(MemoryData data, boolean user) {
		ConcurrentMap<String, MemoryData> entities = user ? users : groups;
		String key = normalize(data.getNameInternal());
		while (true) {
			MemoryData existing = entities.putIfAbsent(key, data);
			if (existing == null || existing == data) return;
			if (!existing.isVirtual()) return;
			if (entities.replace(key, existing, data)) return;
		}
	}

	void remove(MemoryData data, boolean user) {
		(user ? users : groups).remove(normalize(data.getNameInternal()), data);
	}

	boolean rename(MemoryData data, String identifier) {
		if (identifier == null || identifier.trim().isEmpty()) return false;
		synchronized (this) {
			ConcurrentMap<String, MemoryData> entities = data.isUser() ? users : groups;
			String oldKey = normalize(data.getNameInternal());
			String newKey = normalize(identifier);
			MemoryData existing = entities.get(newKey);
			if (existing != null && existing != data && !existing.isVirtual()) return false;
			if (existing != null && existing != data) {
				if (!entities.replace(newKey, existing, data)) return false;
			} else if (existing == null) {
				MemoryData previous = entities.putIfAbsent(newKey, data);
				if (previous != null && previous != data) return false;
			}
			if (!oldKey.equals(newKey)) entities.remove(oldKey, data);
			data.setNameInternal(identifier);
			return true;
		}
	}

	@Override
	public boolean hasUser(String userName) {
		MemoryData data = users.get(normalize(userName));
		return data != null && !data.isVirtual();
	}

	@Override
	public boolean hasGroup(String group) {
		MemoryData data = groups.get(normalize(group));
		return data != null && !data.isVirtual();
	}

	@Override
	public Collection<String> getUserIdentifiers() {
		Set<String> identifiers = new HashSet<>();
		for (MemoryData data : users.values()) {
			if (!data.isVirtual()) identifiers.add(data.getIdentifier());
		}
		return Collections.unmodifiableSet(identifiers);
	}

	@Override
	public Collection<String> getUserNames() {
		Set<String> names = new HashSet<>();
		for (MemoryData data : users.values()) {
			if (!data.isVirtual()) {
				String name = data.getOption("name", null);
				if (name != null) names.add(name);
			}
		}
		return Collections.unmodifiableSet(names);
	}

	@Override
	public Collection<String> getGroupNames() {
		Set<String> names = new HashSet<>();
		for (MemoryData data : groups.values()) {
			if (!data.isVirtual()) names.add(data.getIdentifier());
		}
		return Collections.unmodifiableSet(names);
	}

	@Override
	public List<String> getWorldInheritance(String world) {
		if (world == null || world.isEmpty()) return Collections.emptyList();
		List<String> inheritance = worldInheritance.get(world);
		return inheritance == null ? Collections.<String>emptyList() : inheritance;
	}

	@Override
	public Map<String, List<String>> getAllWorldInheritance() {
		return Collections.unmodifiableMap(new HashMap<>(worldInheritance));
	}

	@Override
	public void setWorldInheritance(String world, List<String> inheritance) {
		if (world == null || world.isEmpty()) return;
		if (inheritance == null || inheritance.isEmpty()) {
			worldInheritance.remove(world);
			return;
		}
		worldInheritance.put(world, Collections.unmodifiableList(new ArrayList<>(inheritance)));
	}

	@Override
	public void writeContents(Writer writer) throws IOException {
	}
}
