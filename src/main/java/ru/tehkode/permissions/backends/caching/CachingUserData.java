package ru.tehkode.permissions.backends.caching;

import ru.tehkode.permissions.PermissionsUserData;

import java.util.concurrent.Callable;
import java.util.concurrent.Executor;

/**
 * User data using a cache.
 */
public class CachingUserData extends CachingData implements PermissionsUserData {
	private final PermissionsUserData userData;
	public CachingUserData(PermissionsUserData userData, Executor executor, Object lock) {
		super(executor, lock);
		this.userData = userData;
	}

	@Override
	protected PermissionsUserData getBackingData() {
		return this.userData;
	}

	@Override
	public boolean setIdentifier(final String identifier) {
		return executeAndWait(new Callable<Boolean>() {
			@Override
			public Boolean call() {
				return getBackingData().setIdentifier(identifier);
			}
		});
	}
}
