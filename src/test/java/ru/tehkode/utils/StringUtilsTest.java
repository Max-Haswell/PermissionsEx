package ru.tehkode.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class StringUtilsTest {
	@Test
	public void implodePreservesWhitespaceInArrayElements() {
		assertEquals(" first ,last ", StringUtils.implode(new String[] { " first ", "last " }, ","));
	}

	@Test
	public void implodeOfEmptyArrayIsEmpty() {
		assertEquals("", StringUtils.implode(new String[0], ","));
	}
}
