package ru.tehkode.permissions.backends.file;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public class FileConfig extends YamlConfiguration {
	private final List<String> lowerCaseSections;
	private final File file, tempFile, oldFile;
	private final Object lock;
	private boolean saveSuppressed;

	public FileConfig(File file) {
		this(file, new Object());
	}

	public FileConfig(File file, Object lock, String... lowerCaseSections) {
		super();
		this.lock = lock;
		this.lowerCaseSections = Arrays.asList(lowerCaseSections);
		this.options().pathSeparator(FileBackend.PATH_SEPARATOR);
		this.file = file;
		this.tempFile = new File(file.getPath() + ".tmp");
		this.oldFile = new File(file.getPath() + ".old");
	}

	public File getFile() {
		return file;
	}

	public void load() throws IOException, InvalidConfigurationException {
		this.load(file);
	}

	public void save() throws IOException {
		if (saveSuppressed) {
			return;
		}

		this.save(tempFile);
		boolean movedOldFile = false;
		if (file.exists()) {
			if (oldFile.exists() && !oldFile.delete()) {
				throw new IOException("Unable to remove previous backup " + oldFile);
			}
			if (!file.renameTo(oldFile)) {
				throw new IOException("Unable to move existing permissions file to backup: " + file);
			}
			movedOldFile = true;
		}

		if (!tempFile.renameTo(file)) {
			if (movedOldFile && !oldFile.renameTo(file)) {
				throw new IOException("Unable to install temporary config " + tempFile
						+ " or restore previous config from " + oldFile);
			}
			throw new IOException("Unable to overwrite config with temporary file! New config is at "
					+ tempFile + (movedOldFile ? ", old config restored from " + oldFile : ""));
		}

		// The new file is already safely installed; a stale backup is preferable to
		// reporting a failed save after the write actually succeeded.
		if (movedOldFile) {
			oldFile.delete();
		}
	}

	public boolean isSaveSuppressed() {
		return saveSuppressed;
	}

	void setSaveSuppressed(boolean saveSuppressed) {
		this.saveSuppressed = saveSuppressed;
	}

	@Override
	public void loadFromString(String contents) throws InvalidConfigurationException {
		synchronized (lock) {
			super.loadFromString(contents);
			for (String sectionKey : lowerCaseSections) {
				ConfigurationSection section = getConfigurationSection(sectionKey);
				if (section != null) {
					for (Map.Entry<String, Object> entry : section.getValues(false).entrySet()) {
						final String lowerString = entry.getKey().toLowerCase(Locale.ROOT);
						if (!lowerString.equals(entry.getKey())) {
							section.set(entry.getKey(), null);
							if (entry.getValue() instanceof  ConfigurationSection) {
								section.createSection(lowerString, ((ConfigurationSection) entry.getValue()).getValues(false));
							} else {
								section.set(lowerString, entry.getValue());
							}
						}
					}
				}
			}
		}
	}

	@Override
	public String saveToString() {
		synchronized (lock) {
			return super.saveToString();
		}
	}

	public boolean isLowerCased(String basePath) {
		return lowerCaseSections.contains(basePath);
	}
}
