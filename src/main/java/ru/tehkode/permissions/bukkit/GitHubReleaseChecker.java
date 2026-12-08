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
	private static final Pattern URL_PATTERN = Pattern.compile("\"html_url\"\\s*:\\s*\"([^\"]+)\"");
	private static final Pattern VERSION_PATTERN = Pattern.compile("[0-9]+(?:\\.[0-9]+)+");

	private final PermissionsEx plugin;
	private final ExecutorService executor;
	private volatile String availableVersion;
	private volatile String releaseUrl;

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
			String url = extract(URL_PATTERN, response);
			if (tag == null || url == null) {
				plugin.getLogger().fine("GitHub latest-release response did not contain a tag and release URL");
				return;
			}

			String remoteVersion = findVersion(tag);
			String localVersion = findVersion(plugin.getDescription().getVersion());
			if (remoteVersion == null || localVersion == null || compareVersions(remoteVersion, localVersion) <= 0) {
				return;
			}

			availableVersion = remoteVersion;
			releaseUrl = url;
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

	static String formatConsoleMessage(String version, String url, boolean russian) {
		String link = "[" + RELEASES_PAGE_URL + "](" + url + ")";
		return russian
				? "Доступно обновление " + version + ". Скачать: " + link
				: "Update " + version + " is available. Download: " + link;
	}

	private void announceToOnlineAdmins() {
		boolean russian = isRussian();
		String plain = formatConsoleMessage(availableVersion, releaseUrl, russian);
		String colored = russian
				? ChatColor.YELLOW + "[PermissionsEx] Доступно обновление " + ChatColor.WHITE + availableVersion
						+ ChatColor.YELLOW + ". Скачать: " + ChatColor.AQUA + releaseUrl
				: ChatColor.YELLOW + "[PermissionsEx] Update " + ChatColor.WHITE + availableVersion
						+ ChatColor.YELLOW + " is available. Download: " + ChatColor.AQUA + releaseUrl;
		plugin.getLogger().warning(plain);
		for (Player player : plugin.getServer().getOnlinePlayers()) {
			if (player.isOp() || player.hasPermission("permissionsex.update")) player.sendMessage(colored);
		}
	}

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent event) {
		if (availableVersion != null && (event.getPlayer().isOp() || event.getPlayer().hasPermission("permissionsex.update"))) {
			boolean russian = isRussian();
			String colored = russian
					? ChatColor.YELLOW + "[PermissionsEx] Доступно обновление " + ChatColor.WHITE + availableVersion
							+ ChatColor.YELLOW + ". Скачать: " + ChatColor.AQUA + releaseUrl
					: ChatColor.YELLOW + "[PermissionsEx] Update " + ChatColor.WHITE + availableVersion
							+ ChatColor.YELLOW + " is available. Download: " + ChatColor.AQUA + releaseUrl;
			event.getPlayer().sendMessage(colored);
		}
	}
}
