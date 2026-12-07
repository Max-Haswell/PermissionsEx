package ru.tehkode.permissions.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;

/**
 * Immutable set of context values used when evaluating permissions.
 *
 * <p>World remains the compatibility context used by existing PEX 1.x calls.
 * File and SQL backends also persist optional context-scoped permission lists;
 * an active context matches a stored scope when it contains all scope values.</p>
 */
public final class PermissionContext {
	private static final PermissionContext EMPTY = new PermissionContext(Collections.<String, String>emptyMap());

	private final Map<String, String> values;

	private PermissionContext(Map<String, String> values) {
		this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
	}

	public static PermissionContext empty() {
		return EMPTY;
	}

	public static PermissionContext of(String key, String value) {
		return EMPTY.with(key, value);
	}

	public static PermissionContext world(String world) {
		return world == null ? EMPTY : of("world", world);
	}

	public PermissionContext with(String key, String value) {
		if (key == null || key.trim().isEmpty()) {
			throw new IllegalArgumentException("Context key must not be empty");
		}
		if (value == null) {
			throw new IllegalArgumentException("Context value must not be null");
		}
		String normalizedKey = key.trim().toLowerCase(Locale.ENGLISH);
		Map<String, String> copy = new LinkedHashMap<>(values);
		copy.put(normalizedKey, value);
		return new PermissionContext(copy);
	}

	public PermissionContext without(String key) {
		if (key == null || !values.containsKey(normalize(key))) {
			return this;
		}
		Map<String, String> copy = new LinkedHashMap<>(values);
		copy.remove(normalize(key));
		return copy.isEmpty() ? EMPTY : new PermissionContext(copy);
	}

	private static String normalize(String key) {
		return key.trim().toLowerCase(Locale.ENGLISH);
	}

	public String get(String key) {
		return key == null ? null : values.get(normalize(key));
	}

	public String getWorld() {
		return get("world");
	}

	public Map<String, String> asMap() {
		return values;
	}

	public boolean isEmpty() {
		return values.isEmpty();
	}

	/** Stable URL-encoded representation used by persistence backends. */
	public String toStorageKey() {
		if (values.isEmpty()) return "__PEX_EMPTY_CONTEXT__";
		try {
			StringBuilder result = new StringBuilder();
			for (Map.Entry<String, String> entry : new TreeMap<>(values).entrySet()) {
				if (result.length() > 0) result.append('&');
				result.append(URLEncoder.encode(entry.getKey(), "UTF-8").replace(".", "%2E"));
				result.append('=');
				result.append(URLEncoder.encode(entry.getValue(), "UTF-8").replace(".", "%2E"));
			}
			return result.toString();
		} catch (UnsupportedEncodingException impossible) {
			throw new IllegalStateException(impossible);
		}
	}

	public static PermissionContext fromStorageKey(String key) {
		if (key == null || key.isEmpty() || "__PEX_EMPTY_CONTEXT__".equals(key)) return empty();
		try {
			PermissionContext context = empty();
			for (String pair : key.split("&")) {
				int separator = pair.indexOf('=');
				if (separator < 0) throw new IllegalArgumentException("Invalid stored permission context");
				context = context.with(URLDecoder.decode(pair.substring(0, separator), "UTF-8"),
						URLDecoder.decode(pair.substring(separator + 1), "UTF-8"));
			}
			return context;
		} catch (UnsupportedEncodingException impossible) {
			throw new IllegalStateException(impossible);
		}
	}

	/**
	 * Returns true when this active context contains every required key/value pair.
	 */
	public boolean matches(PermissionContext required) {
		for (Map.Entry<String, String> entry : required.values.entrySet()) {
			if (!entry.getValue().equals(values.get(entry.getKey()))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof PermissionContext && values.equals(((PermissionContext) other).values);
	}

	@Override
	public int hashCode() {
		return values.hashCode();
	}

	@Override
	public String toString() {
		return "PermissionContext" + values;
	}
}
