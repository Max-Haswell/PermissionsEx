package ru.tehkode.permissions.bukkit;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds descriptions to the generated Bukkit config, whose YAML writer drops comments. */
final class ConfigDocumentation {
	private static final Pattern KEY_LINE = Pattern.compile("^( *)([^#\\s][^:]*):(?:.*)$");

	private ConfigDocumentation() {
	}

	static String addComments(String yaml) throws IOException {
		BufferedReader reader = new BufferedReader(new StringReader(yaml));
		StringBuilder output = new StringBuilder(yaml.length() + 1024);
		List<String> path = new ArrayList<>();
		String line;
		while ((line = reader.readLine()) != null) {
			Matcher matcher = KEY_LINE.matcher(line);
			if (matcher.matches()) {
				String indentation = matcher.group(1);
				int depth = indentation.length() / 2;
				while (path.size() > depth) path.remove(path.size() - 1);
				String key = matcher.group(2).trim();
				path.add(key);
				String[] descriptions = descriptions(path);
				if (descriptions != null) {
					for (String description : descriptions) {
						output.append(indentation).append("# ").append(description).append('\n');
					}
				}
			}
			output.append(line).append('\n');
		}
		return output.toString();
	}

	private static String[] descriptions(List<String> path) {
		String key = join(path);
		if ("multiserver".equals(key)) return new String[] {"Дополнительные настройки для нескольких серверов."};
		if ("multiserver.use-netevents".equals(key)) return new String[] {
				"Включить интеграцию с NetEvents, если этот отдельный плагин установлен."};
		if ("multiserver.server-tags".equals(key)) return new String[] {
				"Список тегов сервера; текущая версия PEX это значение не использует."};
		if ("permissions".equals(key)) return new String[] {
				"Настройки проверки прав и хранилища пользователей и групп."};
		if ("permissions.debug".equals(key)) return new String[] {
				"Включить подробные диагностические сообщения при проверке прав."};
		if ("permissions.allowOps".equals(key)) return new String[] {
				"Давать OP-права игроку, если для проверяемого разрешения нет явного правила."};
		if ("permissions.user-add-groups-last".equals(key)) return new String[] {
				"Добавлять новые группы в конец списка наследования пользователя; false — в начало."};
		if ("permissions.log-players".equals(key)) return new String[] {
				"Записывать в данные пользователя время последнего входа и выхода."};
		if ("permissions.createUserRecords".equals(key)) return new String[] {
				"Создавать сохранённую запись пользователя при его первом обращении."};
		if ("permissions.save-default-group".equals(key)) return new String[] {
				"При создании записи пользователя сохранять также группы по умолчанию."};
		if ("permissions.backend".equals(key)) return new String[] {
				"Имя активного backend-раздела в permissions.backends (например, file или sql)."};
		if ("permissions.informplayers".equals(key)) return new String[] {
				"Настройки уведомлений игроков об изменениях прав."};
		if ("permissions.informplayers.changes".equals(key)) return new String[] {
				"Уведомлять онлайн-игроков об изменениях прав, выполненных командами PEX."};
		if ("permissions.basedir".equals(key)) return new String[] {
				"Базовый каталог PEX; относительный путь считается от каталога сервера."};
		if ("permissions.backends".equals(key)) return new String[] {
				"Настройки доступных хранилищ; permissions.backend выбирает активное."};
		if ("permissions.backends.file".equals(key)) return new String[] {
				"Параметры файлового backend."};
		if ("permissions.backends.file.type".equals(key)) return new String[] {
				"Тип backend для этого раздела; для YAML-файла указывается file."};
		if ("permissions.backends.file.file".equals(key)) return new String[] {
				"Имя файла данных пользователей и групп относительно permissions.basedir."};
		if ("update-check".equals(key)) return new String[] {
				"Проверять наличие новых стабильных версий на GitHub и уведомлять администраторов.",
				"Плагин только сообщает об обновлении и никогда не скачивает и не устанавливает JAR."};
		return null;
	}

	private static String join(List<String> path) {
		StringBuilder result = new StringBuilder();
		for (String part : path) {
			if (result.length() > 0) result.append('.');
			result.append(part);
		}
		return result.toString();
	}
}
