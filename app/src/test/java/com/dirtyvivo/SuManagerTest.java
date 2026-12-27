package com.dirtyvivo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SuManagerTest {
    @Test public void testedManagersAreSupported() {
        assertTrue(SuManager.isSupportedManager(SuManager.OFFICIAL_PACKAGE));
        assertTrue(SuManager.isSupportedManager(SuManager.NEXT_PACKAGE));
        assertTrue(SuManager.usesOfficialLkm(SuManager.OFFICIAL_PACKAGE));
        assertFalse(SuManager.usesOfficialLkm(SuManager.NEXT_PACKAGE));
    }

    @Test public void knownForkIsExperimentalNotSupported() {
        assertTrue(SuManager.isKnownManager("com.sukisu.ultra"));
        assertFalse(SuManager.isSupportedManager("com.sukisu.ultra"));
        assertNotNull(SuManager.info("com.resukisu.resukisu"));
        assertTrue(SuManager.info("com.resukisu.resukisu").experimental);
    }

    @Test public void lkmTypeAndUnknownFallback() {
        assertEquals("ksu", SuManager.lkmTypeId(SuManager.OFFICIAL_PACKAGE));
        assertEquals("next", SuManager.lkmTypeId(SuManager.NEXT_PACKAGE));
        assertEquals("next", SuManager.lkmTypeId("com.example.unknown"));
        assertFalse(SuManager.isKnownManager("com.example.unknown"));
    }
}
