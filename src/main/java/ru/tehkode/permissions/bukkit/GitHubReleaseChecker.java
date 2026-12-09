package ru.tehkode.permissions.bukkit;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only checker for the latest stable GitHub release. */
final class GitHubReleaseChecker implements Listener {
	private static final String LATEST_RELEASE_API =
			"https://api.github.com/repos/Max-Haswell/PermissionsEx/releases/latest";
	private static final String RELEASES_PAGE_URL = "https://github.com/Max-Haswell/PermissionsEx/releases";
	private static final Pattern TAG_PATTERN = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
	private static final Pattern VERSION_PATTERN = Pattern.compile("[0-9]+(?:\\.[0-9]+)+");

	private final PermissionsEx plugin;
	private final ExecutorService executor;
	private volatile String availableVersion;

	GitHubReleaseChecker(PermissionsEx plugin) {
		this.plugin = plugin;
		this.executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
			@Override
			public Thread newThread(Runnable runnable) {
				Thread thread = new Thread(runnable, "PermissionsEx-GitHub-update-check");
				thread.setDaemon(true);
				return thread;
			}
		});
	}

	void start() {
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
		executor.submit(new Runnable() {
			@Override
			public void run() {
				checkForUpdate();
			}
		});
	}

	void shutdown() {
		executor.shutdownNow();
	}

	private void checkForUpdate() {
		HttpURLConnection connection = null;
		try {
			connection = (HttpURLConnection) new URL(LATEST_RELEASE_API).openConnection();
			connection.setRequestMethod("GET");
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(5000);
			connection.setRequestProperty("Accept", "application/vnd.github+json");
			connection.setRequestProperty("User-Agent", "PermissionsEx-update-check/1.x");
			int status = connection.getResponseCode();
			if (status != HttpURLConnection.HTTP_OK) {
				plugin.getLogger().fine("GitHub update check returned HTTP " + status);
				return;
			}

			String response = readResponse(connection.getInputStream());
			String tag = extract(TAG_PATTERN, response);
			if (tag == null) {
				plugin.getLogger().fine("GitHub latest-release response did not contain a tag");
				return;
			}

			String remoteVersion = findVersion(tag);
			String localVersion = findVersion(plugin.getDescription().getVersion());
			if (remoteVersion == null || localVersion == null || compareVersions(remoteVersion, localVersion) <= 0) {
				return;
			}

			availableVersion = remoteVersion;
			plugin.getServer().getScheduler().runTask(plugin, new Runnable() {
				@Override
				public void run() {
					announceToOnlineAdmins();
				}
			});
		} catch (Exception e) {
			// Update checking must never prevent PEX startup or flood server logs if GitHub is unavailable.
			plugin.getLogger().fine("Could not check for PermissionsEx updates: " + e.getMessage());
		} finally {
			if (connection != null) connection.disconnect();
		}
	}

	private static String readResponse(InputStream stream) throws Exception {
		BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
		try {
			StringBuilder response = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				response.append(line);
				if (response.length() > 1024 * 1024) {
					throw new IllegalStateException("GitHub response exceeded 1 MiB");
				}
			}
			return response.toString();
		} finally {
			reader.close();
		}
	}

	private static String extract(Pattern pattern, String json) {
		Matcher matcher = pattern.matcher(json);
		return matcher.find() ? unescapeJsonString(matcher.group(1)) : null;
	}

	private static String unescapeJsonString(String value) {
		return value.replace("\\/", "/").replace("\\\"", "\"").replace("\\\\", "\\");
	}

	private static String findVersion(String value) {
		if (value == null) return null;
		Matcher matcher = VERSION_PATTERN.matcher(value);
		return matcher.find() ? matcher.group() : null;
	}

	static int compareVersions(String left, String right) {
		List<Integer> leftParts = versionParts(left);
		List<Integer> rightParts = versionParts(right);
		if (leftParts == null || rightParts == null) throw new IllegalArgumentException("Invalid version number");
		int size = Math.max(leftParts.size(), rightParts.size());
		for (int i = 0; i < size; i++) {
			int leftPart = i < leftParts.size() ? leftParts.get(i) : 0;
			int rightPart = i < rightParts.size() ? rightParts.get(i) : 0;
			if (leftPart != rightPart) return leftPart < rightPart ? -1 : 1;
		}
		return 0;
	}

	private static List<Integer> versionParts(String version) {
		String numericVersion = findVersion(version);
		if (numericVersion == null) return null;
		String[] pieces = numericVersion.split("\\.");
		List<Integer> result = new ArrayList<>(pieces.length);
		try {
			for (String piece : pieces) result.add(Integer.parseInt(piece));
		} catch (NumberFormatException e) {
			return null;
		}
		return result;
	}

	private boolean isRussian() {
		return isRussianLanguage(System.getProperty("haswellcore.language"));
	}

	static boolean isRussianLanguage(String language) {
		return language != null && "ru".equalsIgnoreCase(language.trim());
	}

	static String[] formatConsoleMessages(String availableVersion, String installedVersion, boolean russian) {
		String newest = "v" + findVersion(availableVersion);
		String installed = "v" + findVersion(installedVersion);
		String link = "[" + RELEASES_PAGE_URL + "](" + RELEASES_PAGE_URL + ")";
		return russian
				? new String[] {
						"Доступна новая версия PermissionsEx: " + newest + " (у вас " + installed + ").",
						"Скачать: " + link
				}
				: new String[] {
						"A new version of PermissionsEx is available: " + newest + " (you have " + installed + ").",
						"Download: " + link
				};
	}

	private String[] formatPlayerMessages(boolean russian) {
		String newest = "v" + availableVersion;
		String installed = "v" + findVersion(plugin.getDescription().getVersion());
		return russian
				? new String[] {
						ChatColor.YELLOW + "[PermissionsEx] Доступна новая версия PermissionsEx: "
								+ ChatColor.WHITE + newest + ChatColor.YELLOW + " (у вас "
								+ ChatColor.WHITE + installed + ChatColor.YELLOW + ").",
						ChatColor.YELLOW + "[PermissionsEx] Скачать: " + ChatColor.AQUA + RELEASES_PAGE_URL
				}
				: new String[] {
						ChatColor.YELLOW + "[PermissionsEx] A new version of PermissionsEx is available: "
								+ ChatColor.WHITE + newest + ChatColor.YELLOW + " (you have "
								+ ChatColor.WHITE + installed + ChatColor.YELLOW + ").",
						ChatColor.YELLOW + "[PermissionsEx] Download: " + ChatColor.AQUA + RELEASES_PAGE_URL
				};
	}

	private void announceToOnlineAdmins() {
		boolean russian = isRussian();
		String[] messages = formatConsoleMessages(availableVersion, plugin.getDescription().getVersion(), russian);
		for (String message : messages) plugin.getLogger().warning(message);

		String[] playerMessages = formatPlayerMessages(russian);
		for (Player player : plugin.getServer().getOnlinePlayers()) {
			if (player.isOp() || player.hasPermission("permissionsex.update")) {
				for (String message : playerMessages) player.sendMessage(message);
			}
		}
	}

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent event) {
		if (availableVersion != null && (event.getPlayer().isOp() || event.getPlayer().hasPermission("permissionsex.update"))) {
			for (String message : formatPlayerMessages(isRussian())) event.getPlayer().sendMessage(message);
		}
	}

}
