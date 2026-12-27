package com.dirtyvivo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StepMapperTest {
    @Test public void mapsTimestampedStepLine() {
        assertEquals(R.string.step_3, StepMapper.resForLog("12:00:00.000 --- step 3: finding hooks_defend hooks"));
        assertEquals(40, StepMapper.percentForRes(R.string.step_3));
    }

    @Test public void mapsDoneAndError() {
        assertEquals(R.string.step_done, StepMapper.resForLog("DONE: KernelSU + su active"));
        assertEquals(R.string.step_failed, StepMapper.resForLog("ERROR: step 1 failed."));
        assertEquals(100, StepMapper.percentForRes(R.string.step_done));
    }

    @Test public void unknownLineKeepsZero() {
        assertEquals(0, StepMapper.resForLog("hello world"));
        assertEquals(-1, StepMapper.percentForRes(0));
    }
}
