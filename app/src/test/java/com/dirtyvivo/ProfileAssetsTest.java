package com.dirtyvivo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import org.junit.Test;

public final class ProfileAssetsTest {
    private static DeviceSupport.Profile profile(String id) {
        return new DeviceSupport.Profile(id, "test", new String[]{"V2514"},
                "6.12.58-android16-6-g09eda8c8505a-ab15950084-4k",
                new String[]{"PD2502F_EX_A_17.1.18.2.W20"}, 0L, "", false, true, "",
                "vivo_exp", Collections.<String, String>emptyMap());
    }

    @Test public void x300UsesDedicatedAssets() {
        DeviceSupport.Profile x300 = profile("x300pro");
        assertTrue(ProfileAssets.isX300(x300));
        assertEquals("vivo_exp_x300", ProfileAssets.asset(x300, "vivo_exp"));
        assertEquals("hkdprobe_x300", ProfileAssets.asset(x300, "hkdprobe"));
        assertEquals("ksloader_x300", ProfileAssets.asset(x300, "ksloader"));
        assertEquals("kernelsu_x300.ko", ProfileAssets.koAsset(x300, false));
        assertEquals("kernelsu_official_x300.ko", ProfileAssets.koAsset(x300, true));
        assertEquals("setmgr", ProfileAssets.asset(x300, "setmgr"));
        assertEquals(8, ProfileAssets.required(x300).length);
    }

    @Test public void x500UsesDedicatedAssets() {
        DeviceSupport.Profile x500 = profile("x500promax");
        assertTrue(ProfileAssets.isX500(x500));
        assertFalse(ProfileAssets.isX300(x500));
        assertEquals("vivo_exp_x500", ProfileAssets.asset(x500, "vivo_exp"));
        assertEquals("hkdprobe_x500", ProfileAssets.asset(x500, "hkdprobe"));
        assertEquals("ksloader_x500", ProfileAssets.asset(x500, "ksloader"));
        assertEquals("kernelsu_x500.ko", ProfileAssets.koAsset(x500, false));
        assertEquals("kernelsu_official_x500.ko", ProfileAssets.koAsset(x500, true));
        assertEquals("setmgr", ProfileAssets.asset(x500, "setmgr"));
        assertEquals(8, ProfileAssets.required(x500).length);
    }

    @Test public void x200KeepsOriginalAssets() {
        DeviceSupport.Profile x200 = profile("new");
        assertFalse(ProfileAssets.isX300(x200));
        assertEquals("vivo_exp", ProfileAssets.asset(x200, "vivo_exp"));
        assertEquals("kernelsu.ko", ProfileAssets.koAsset(x200, false));
    }
}
