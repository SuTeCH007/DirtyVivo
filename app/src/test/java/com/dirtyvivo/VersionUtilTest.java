package com.dirtyvivo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VersionUtilTest {
    @Test public void newerPatchWins() {
        assertTrue(VersionUtil.compareVersions("1.2.6", "1.2.5") > 0);
    }

    @Test public void leadingVAndEqualVersions() {
        assertEquals(0, VersionUtil.compareVersions("v1.2.5", "1.2.5"));
    }

    @Test public void numericNotLexicographic() {
        assertTrue(VersionUtil.compareVersions("1.10", "1.2") > 0);
        assertTrue(VersionUtil.compareVersions("v1.2.5", "v1.2.4") > 0);
    }

    @Test public void nullIsSafe() {
        assertEquals(0, VersionUtil.compareVersions(null, null));
    }
}
