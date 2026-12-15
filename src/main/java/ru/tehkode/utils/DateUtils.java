package ru.tehkode.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Locale;

public class DateUtils {
	protected final static Pattern INTERVAL_PATTERN = Pattern.compile(
			"((?:\\d+)(?:\\.\\d+)?)\\s*(seconds?|minutes?|hours?|days?|weeks?|months?|years?|s|m|h|d|w)",
			Pattern.CASE_INSENSITIVE);

	public static int parseInterval(String arg) {
		if (arg == null) {
			throw new NumberFormatException("Interval must not be null");
		}
		String input = arg.trim();
		if (input.matches("^\\d+$")) {
			return Integer.parseInt(input);
		}
		if (input.isEmpty()) {
			throw new NumberFormatException("Interval must not be empty");
		}

		Matcher match = INTERVAL_PATTERN.matcher(input);
		BigDecimal interval = BigDecimal.ZERO;
		int consumed = 0;
		boolean found = false;
		while (match.find()) {
			if (!input.substring(consumed, match.start()).trim().isEmpty()) {
				throw new NumberFormatException("Invalid interval: " + arg);
			}
			found = true;
			BigDecimal amount = new BigDecimal(match.group(1));
			BigDecimal seconds = amount.multiply(BigDecimal.valueOf(getSecondsIn(match.group(2))));
			interval = interval.add(seconds);
			consumed = match.end();
		}
		if (!found || !input.substring(consumed).trim().isEmpty()) {
			throw new NumberFormatException("Invalid interval: " + arg);
		}
		BigDecimal roundedInterval = interval.setScale(0, RoundingMode.HALF_UP);
		// A positive duration that rounds to zero would be interpreted by callers as permanent.
		if (interval.signum() > 0 && roundedInterval.signum() == 0) {
			roundedInterval = BigDecimal.ONE;
		}
		if (roundedInterval.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
			throw new NumberFormatException("Interval is too large: " + arg);
		}
		return roundedInterval.intValueExact();
	}

	public static int getSecondsIn(String type) {
		type = type.toLowerCase(Locale.ROOT);
		return Interval.byLabel(type).value();
	}
}
