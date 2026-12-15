package ru.tehkode.utils;

import org.junit.Assert;
import org.junit.Test;

import java.util.Locale;

public class DateUtilsTest {

    @Test
    public void testParseIntervalBySeconds() throws Exception {
        int result = DateUtils.parseInterval("1000");

        Assert.assertEquals(1000, result);
    }

    @Test
    public void testParseIntervalByPhrase() throws Exception {
        int result = DateUtils.parseInterval("1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds");

        // 7 + 6*60 + 5*3600 + 4*3600*24 + 3*7*3600*24 + 2*30*3600*24 + 1*12*30*3600*24
        Assert.assertEquals(38466367,  result);
    }

    @Test
    public void testParseIntervalByShortcutPhrase() throws Exception {
        int result = DateUtils.parseInterval("3 w 4 d 5 h 6 m 7 s");

        // 7 + 6*60 + 5*3600 + 4*3600*24 + 3*7*3600*24
        Assert.assertEquals(2178367,  result);
    }

    @Test
    public void testParseIntervalByFloatPhrase() throws Exception {
        int result = DateUtils.parseInterval("7 s 1.5 m");

        // 7 + 1.5 * 60 = 7 + 90
        Assert.assertEquals(97,  result);
    }

    @Test
    public void testParseIntervalWithTightSyntax() throws Exception {
        int result = DateUtils.parseInterval("7s 6m 1day");

        // 7 + 6 * 60 + 3600*24
        Assert.assertEquals(86767,  result);
    }

    @Test
    public void testParseIntervalAcceptsPluralUnits() {
        Assert.assertEquals(172800, DateUtils.parseInterval("2 days"));
    }

    @Test
    public void testParseIntervalSumsFractionalPartsBeforeRounding() {
        Assert.assertEquals(1, DateUtils.parseInterval("0.4s 0.4s 0.4s"));
        Assert.assertEquals(1, DateUtils.parseInterval("0.5s 0.5s"));
    }

    @Test
    public void testPositiveSubsecondDurationCannotBecomePermanentZero() {
        Assert.assertEquals(1, DateUtils.parseInterval("0.1s"));
        Assert.assertEquals(0, DateUtils.parseInterval("0s"));
        Assert.assertEquals(0, DateUtils.parseInterval("0"));
    }

    @Test
    public void testParseIntervalRoundsBeforeCheckingMaximumValue() {
        Assert.assertEquals(Integer.MAX_VALUE, DateUtils.parseInterval("2147483647s 0.4s"));
    }

    @Test(expected = NumberFormatException.class)
    public void testParseIntervalRejectsRoundedOverflow() {
        DateUtils.parseInterval("2147483647s 0.5s");
    }

    @Test(expected = NumberFormatException.class)
    public void testParseIntervalRejectsUnparsedTrailingText() {
        DateUtils.parseInterval("1hgarbage");
    }

    @Test(expected = NumberFormatException.class)
    public void testParseIntervalRejectsOverflowInsteadOfWrapping() {
        DateUtils.parseInterval("2147483647s 1s");
    }

    @Test
    public void testUnitParsingIsIndependentOfDefaultLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            Assert.assertEquals(60, DateUtils.getSecondsIn("MINUTE"));
        } finally {
            Locale.setDefault(original);
        }
    }
}
