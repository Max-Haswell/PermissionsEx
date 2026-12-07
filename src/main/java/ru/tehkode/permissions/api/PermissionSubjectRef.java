package ru.tehkode.permissions.api;

/** Stable identifier for a PEX subject, independent of a loaded entity instance. */
public final class PermissionSubjectRef {
	public enum Type {
		USER,
		GROUP
	}

	private final Type type;
	private final String identifier;

	public PermissionSubjectRef(Type type, String identifier) {
		if (type == null) {
			throw new IllegalArgumentException("Subject type must not be null");
		}
		if (identifier == null || identifier.trim().isEmpty()) {
			throw new IllegalArgumentException("Subject identifier must not be empty");
		}
		this.type = type;
		this.identifier = identifier;
	}

	public static PermissionSubjectRef user(String identifier) {
		return new PermissionSubjectRef(Type.USER, identifier);
	}

	public static PermissionSubjectRef group(String identifier) {
		return new PermissionSubjectRef(Type.GROUP, identifier);
	}

	public Type getType() {
		return type;
	}

	public String getIdentifier() {
		return identifier;
	}

	@Override
	public boolean equals(Object other) {
		if (!(other instanceof PermissionSubjectRef)) {
			return false;
		}
		PermissionSubjectRef ref = (PermissionSubjectRef) other;
		return type == ref.type && identifier.equalsIgnoreCase(ref.identifier);
	}

	@Override
	public int hashCode() {
		int identifierHash = 0;
		for (int i = 0; i < identifier.length(); i++) {
			char character = identifier.charAt(i);
			identifierHash = 31 * identifierHash + Character.toLowerCase(Character.toUpperCase(character));
		}
		return 31 * type.hashCode() + identifierHash;
	}

	@Override
	public String toString() {
		return type.name().toLowerCase(java.util.Locale.ENGLISH) + ":" + identifier;
	}
}
