package ru.tehkode.permissions.backends.caching;

import ru.tehkode.permissions.PermissionsData;
import ru.tehkode.permissions.ContextualPermissionsData;
import ru.tehkode.permissions.api.PermissionContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;

/**
 * Data backend implementing a simple cache
 */
public abstract class CachingData implements ContextualPermissionsData {
	private static final ThreadLocal<IdentityHashMap<Object, Boolean>> EXECUTOR_LOCKS =
			new ThreadLocal<IdentityHashMap<Object, Boolean>>() {
				@Override
				protected IdentityHashMap<Object, Boolean> initialValue() {
					return new IdentityHashMap<>();
				}
			};
	private final Executor executor;
	protected final Object lock;
	private Map<String, List<String>> permissions;
	private Map<PermissionContext, List<String>> contextualPermissions;
	private Map<String, Map<String, String>> options;
	private Map<String, List<String>> parents;
	private volatile Set<String> worlds;

	public CachingData(Executor executor, Object lock) {
		this.executor = executor;
		this.lock = lock;
	}

	protected void execute(final Runnable run) {
		executeWithLock(run);
	}

	private void executeWithLock(final Runnable run) {
		executor.execute(new Runnable() {
			@Override
			public void run() {
				IdentityHashMap<Object, Boolean> activeLocks = EXECUTOR_LOCKS.get();
				boolean alreadyActive = activeLocks.containsKey(lock);
				activeLocks.put(lock, Boolean.TRUE);
				try {
					synchronized (lock) {
						run.run();
					}
				} finally {
					if (!alreadyActive) activeLocks.remove(lock);
					if (activeLocks.isEmpty()) EXECUTOR_LOCKS.remove();
				}
			}
		});
	}

	private boolean isExecutingWithLock() {
		IdentityHashMap<Object, Boolean> activeLocks = EXECUTOR_LOCKS.get();
		boolean active = activeLocks.containsKey(lock);
		if (activeLocks.isEmpty()) EXECUTOR_LOCKS.remove();
		return active;
	}

	protected <T> T executeAndWait(final Callable<T> operation) {
		final FutureTask<T> task = new FutureTask<>(operation);
		if (isExecutingWithLock()) {
			task.run();
		} else {
			synchronized (lock) {
				executeWithLock(new Runnable() {
					@Override
					public void run() {
						task.run();
					}
				});
			}
		}
		try {
			return task.get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new RuntimeException("Interrupted while waiting for cached data operation", e);
		} catch (ExecutionException e) {
			Throwable cause = e.getCause();
			if (cause instanceof RuntimeException) {
				throw (RuntimeException) cause;
			}
			if (cause instanceof Error) {
				throw (Error) cause;
			}
			throw new RuntimeException(cause);
		}
	}

	protected abstract PermissionsData getBackingData();

	protected void loadPermissions() {
		synchronized (lock) {
			this.permissions = new HashMap<>(getBackingData().getPermissionsMap());
		}
	}

	protected void loadContextualPermissions() {
		synchronized (lock) {
			contextualPermissions = new HashMap<>();
			if (getBackingData() instanceof ContextualPermissionsData) {
				for (Map.Entry<PermissionContext, List<String>> entry :
						((ContextualPermissionsData) getBackingData()).getContextualPermissions().entrySet()) {
					contextualPermissions.put(entry.getKey(), new ArrayList<>(entry.getValue()));
				}
			}
		}
	}

	@Override
	public Map<PermissionContext, List<String>> getContextualPermissions() {
		synchronized (lock) {
			if (contextualPermissions == null) loadContextualPermissions();
			Map<PermissionContext, List<String>> copy = new HashMap<>();
			for (Map.Entry<PermissionContext, List<String>> entry : contextualPermissions.entrySet()) {
				copy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
			}
			return Collections.unmodifiableMap(copy);
		}
	}

	@Override
	public void setContextualPermissions(final PermissionContext context, List<String> permissions) {
		if (context == null) throw new IllegalArgumentException("Context must not be null");
		if (!(getBackingData() instanceof ContextualPermissionsData)) {
			throw new UnsupportedOperationException("Backing data does not support contextual permissions");
		}
		final List<String> safePermissions = permissions == null ? null : new ArrayList<>(permissions);
		synchronized (lock) {
			if (contextualPermissions == null) loadContextualPermissions();
			if (safePermissions == null || safePermissions.isEmpty()) contextualPermissions.remove(context);
			else contextualPermissions.put(context, safePermissions);
			execute(new Runnable() {
				@Override public void run() {
					((ContextualPermissionsData) getBackingData()).setContextualPermissions(context, safePermissions);
				}
			});
		}
	}

	protected void loadOptions() {
		synchronized (lock) {
			this.options = new HashMap<>();
			for (Map.Entry<String, Map<String, String>> e : getBackingData().getOptionsMap().entrySet()) {
				Map<String, String> optionValues = new HashMap<>();
				for (Map.Entry<String, String> option : e.getValue().entrySet()) {
					if (option.getValue() != null && !option.getValue().isEmpty()) {
						optionValues.put(option.getKey(), option.getValue());
					}
				}
				if (!optionValues.isEmpty()) this.options.put(e.getKey(), optionValues);
			}
		}
	}

	protected void loadInheritance() {
		synchronized (lock) {
			this.parents = new HashMap<>(getBackingData().getParentsMap());
		}
	}

	protected void clearCache() {
		synchronized (lock) {
			permissions = null;
			contextualPermissions = null;
			options = null;
			parents = null;
			clearWorldsCache();
		}
	}

	@Override
	public void load() {
		synchronized (lock) {
			getBackingData().load();
			loadInheritance();
			loadContextualPermissions();
			loadOptions();
			loadPermissions();
		}
	}

	@Override
	public String getIdentifier() {
		return getBackingData().getIdentifier();
	}

	@Override
	public List<String> getPermissions(String worldName) {
		synchronized (lock) {
			if (permissions == null) {
				loadPermissions();
			}
			List<String> ret = permissions.get(worldName);
			return ret == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<>(ret));
		}
	}

	@Override
	public void setPermissions(List<String> permissions, final String worldName) {
		final List<String> safePermissions = permissions == null
				? Collections.<String>emptyList() : new ArrayList<>(permissions);
		synchronized (lock) {
			if (this.permissions == null) {
				loadPermissions();
			}
			this.permissions.put(worldName, safePermissions);
			clearWorldsCache();
			execute(new Runnable() {
				@Override
				public void run() {
					getBackingData().setPermissions(safePermissions, worldName);
				}
			});
		}
	}

	@Override
	public Map<String, List<String>> getPermissionsMap() {
		synchronized (lock) {
			if (permissions == null) {
				loadPermissions();
			}

			Map<String, List<String>> ret = new HashMap<>();
			for (Map.Entry<String, List<String>> e : permissions.entrySet()) {
				ret.put(e.getKey(), Collections.unmodifiableList(new ArrayList<>(e.getValue())));
			}
			return Collections.unmodifiableMap(ret);
		}
	}

	@Override
	public Set<String> getWorlds() {
		synchronized (lock) {
			if (worlds == null) {
				if (permissions == null) loadPermissions();
				if (options == null) loadOptions();
				if (parents == null) loadInheritance();
				Set<String> knownWorlds = new HashSet<>();
				addWorldsWithData(knownWorlds, permissions);
				addWorldsWithData(knownWorlds, options);
				addWorldsWithData(knownWorlds, parents);
				worlds = Collections.unmodifiableSet(knownWorlds);
			}
			return worlds;
		}
	}

	private static void addWorldsWithData(Set<String> worlds, Map<String, ?> dataByWorld) {
		for (Map.Entry<String, ?> entry : dataByWorld.entrySet()) {
			String world = entry.getKey();
			Object data = entry.getValue();
			if (world != null && !world.isEmpty() && data != null && !isEmpty(data)) {
				worlds.add(world);
			}
		}
	}

	private static boolean isEmpty(Object data) {
		if (data instanceof List<?>) return ((List<?>) data).isEmpty();
		if (data instanceof Map<?, ?>) return ((Map<?, ?>) data).isEmpty();
		return false;
	}

	protected void clearWorldsCache() {
		worlds = null;
	}

	@Override
	public String getOption(String option, String worldName) {
		synchronized (lock) {
			if (options == null) {
				loadOptions();
			}
			Map<String, String> worldOpts = options.get(worldName);
			return worldOpts == null ? null : worldOpts.get(option);
		}
	}

	@Override
	public void setOption(final String option, final String value, final String world) {
		final String storedValue = value == null || value.isEmpty() ? null : value;
		synchronized (lock) {
			if (options == null) {
				loadOptions();
			}
			Map<String, String> optionsMap = options.get(world);
			if (optionsMap == null && storedValue != null) {
				optionsMap = new HashMap<>();
				options.put(world, optionsMap);
			}
			if (storedValue == null) {
				if (optionsMap != null) {
					optionsMap.remove(option);
					if (optionsMap.isEmpty()) options.remove(world);
				}
			} else {
				optionsMap.put(option, storedValue);
			}
			clearWorldsCache();
			execute(new Runnable() {
				@Override
				public void run() {
					getBackingData().setOption(option, storedValue, world);
				}
			});
		}
	}

	@Override
	public Map<String, String> getOptions(String worldName) {
		synchronized (lock) {
			if (options == null) {
				loadOptions();
			}
			Map<String, String> opts = options.get(worldName);
			return opts == null ? Collections.<String, String>emptyMap()
					: Collections.unmodifiableMap(new HashMap<>(opts));
		}
	}

	@Override
	public Map<String, Map<String, String>> getOptionsMap() {
		synchronized (lock) {
			if (options == null) {
				loadOptions();
			}
			Map<String, Map<String, String>> ret = new HashMap<>();
			for (Map.Entry<String, Map<String, String>> e : options.entrySet()) {
				ret.put(e.getKey(), Collections.unmodifiableMap(new HashMap<>(e.getValue())));
			}
			return Collections.unmodifiableMap(ret);
		}
	}

	@Override
	public List<String> getParents(String worldName) {
		synchronized (lock) {
			if (parents == null) {
				loadInheritance();
			}

			List<String> worldParents = parents.get(worldName);
			return worldParents == null ? Collections.<String>emptyList()
					: Collections.unmodifiableList(new ArrayList<>(worldParents));
		}
	}

	@Override
	public void setParents(final List<String> rawParents, final String worldName) {
		final List<String> safeParents = rawParents == null
				? Collections.<String>emptyList() : new ArrayList<>(rawParents);
		synchronized (lock) {
			if (this.parents == null) {
				loadInheritance();
			}
			this.parents.put(worldName, Collections.unmodifiableList(new ArrayList<>(safeParents)));
			clearWorldsCache();
			execute(new Runnable() {
				@Override
				public void run() {
					getBackingData().setParents(safeParents, worldName);
				}
			});
		}
	}

	@Override
	public boolean isVirtual() {
		return getBackingData().isVirtual();
	}

	@Override
	public void save() {
		synchronized (lock) {
			execute(new Runnable() {
				@Override
				public void run() {
					getBackingData().save();
				}
			});
		}
	}

	@Override
	public void remove() {
		executeAndWait(new Callable<Void>() {
			@Override
			public Void call() {
				getBackingData().remove();
				clearCache();
				return null;
			}
		});
	}

	@Override
	public Map<String, List<String>> getParentsMap() {
		synchronized (lock) {
			if (parents == null) {
				loadInheritance();
			}
			Map<String, List<String>> ret = new HashMap<>();
			for (Map.Entry<String, List<String>> e : parents.entrySet()) {
				ret.put(e.getKey(), Collections.unmodifiableList(new ArrayList<>(e.getValue())));
			}
			return Collections.unmodifiableMap(ret);
		}
	}
}
