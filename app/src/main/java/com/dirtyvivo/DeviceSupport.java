package com.dirtyvivo;

import android.os.Build;

/**
 * Hard build/profile gate. Everything in the exploit chain (CVE-2026-99491
 * offsets, hooks_defend addresses, kernelsu.ko vermagic/symbol table) is
 * specific to this exact vivo build.
 */
public final class DeviceSupport {
    public static final String EXPECTED_MODEL = "V2413";
    public static final String EXPECTED_BUILD = "PD2405F_EX_A_17.2.12.1.W30";
    public static final String EXPECTED_KERNEL = "6.6.127-android15-8-g9219fdbf541a-ab16467006-4k";

    private DeviceSupport() {}

    public static String kernelRelease() {
        String k = System.getProperty("os.version", "");
        return k == null ? "" : k;
    }

    public static boolean isSupportedBuild() {
        return EXPECTED_BUILD.equals(Build.DISPLAY) && EXPECTED_KERNEL.equals(kernelRelease());
    }

    public static boolean isSupported() {
        return isSupportedBuild() && EXPECTED_MODEL.equals(Build.MODEL);
    }

    public static String mismatchSummary() {
        return "build " + Build.DISPLAY + ", kernel " + kernelRelease();
    }
}
