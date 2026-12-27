package com.dirtyvivo;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProfileMatchTest {
    @Test public void exactBuildMatches() {
        assertTrue(ProfileMatch.buildMatches("PD2405F_EX_A_17.2.12.1.W30", "PD2405F_EX_A_17.2.12.1.W30"));
    }

    @Test public void buildWithDotSuffixMatches() {
        assertTrue(ProfileMatch.buildMatches("PD2405F_EX_A_17.2.12.1.W30.V000L1", "PD2405F_EX_A_17.2.12.1.W30"));
    }

    @Test public void differentBuildDoesNotMatch() {
        assertFalse(ProfileMatch.buildMatches("PD2405F_EX_A_17.2.12.1.W31", "PD2405F_EX_A_17.2.12.1.W30"));
        assertFalse(ProfileMatch.buildMatches(null, "PD2405F_EX_A_17.2.12.1.W30"));
    }

    @Test public void modelMatchIsExact() {
        String[] models = {"V2502", "V2502A", "V2502W"};
        assertTrue(ProfileMatch.modelMatches(models, "V2502A"));
        assertFalse(ProfileMatch.modelMatches(models, "V2413"));
        assertFalse(ProfileMatch.modelMatches(null, "V2413"));
    }
}
