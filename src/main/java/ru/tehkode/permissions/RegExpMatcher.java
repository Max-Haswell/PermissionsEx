package ru.tehkode.permissions;

import ru.tehkode.permissions.bukkit.ErrorReport;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class RegExpMatcher implements PermissionMatcher {
	public static final String RAW_REGEX_CHAR = "$";
	protected static Pattern rangeExpression = Pattern.compile("(\\d+)-(\\d+)");
	private static final int MAX_CACHED_PATTERNS = 500;

	private final Map<String, Pattern> patternCache = new LinkedHashMap<String, Pattern>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Pattern> eldest) {
			return size() > MAX_CACHED_PATTERNS;
		}
	};

	@Override
	public boolean isMatches(String expression, String permission) {
		try {
			return getPattern(expression).matcher(permission).matches();
		} catch (RuntimeException e) {
			ErrorReport.handleError("While checking for regex match for " + permission + " against expression " + expression, e);
			return false;
		}
	}

	private Pattern getPattern(String expression) {
		synchronized (patternCache) {
			Pattern pattern = patternCache.get(expression);
			if (pattern == null) {
				pattern = createPattern(expression);
				patternCache.put(expression, pattern);
			}
			return pattern;
		}
	}

	protected static Pattern createPattern(String expression) {
		try {
			return Pattern.compile(prepareRegexp(expression), Pattern.CASE_INSENSITIVE);
		} catch (PatternSyntaxException e) {
			return Pattern.compile(Pattern.quote(expression), Pattern.CASE_INSENSITIVE);
		}
	}

	public static String prepareRegexp(String expression) {
		if (expression.startsWith("-")) {
			expression = expression.substring(1);
		}

		if (expression.startsWith("#")) {
			expression = expression.substring(1);
		}

		boolean rawRegexp = expression.startsWith(RAW_REGEX_CHAR);
		if (rawRegexp) {
			expression = expression.substring(1);
		}

		return rawRegexp ? expression : expression.replace(".", "\\.").replace("*", "(.*)");
	}
}
