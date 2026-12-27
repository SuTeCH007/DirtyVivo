package com.dirtyvivo;

import android.os.Build;

/**
 * Hard build/profile gate. Every exploit static address, hooks_defend target
 * and kernel-module vermagic/symbol table is tied to an exact kernel profile.
 */
public final class DeviceSupport {
    public static final String EXPECTED_MODEL = "V2413";

    public static final class Profile {
        public final String id;
        public final String kernelRelease;
        public final String[] builds;
        public final long panicOnOops;
        public final String vrScanDeltaHex;
        public final boolean tested;

        Profile(String id, String kernelRelease, String[] builds,
                long panicOnOops, String vrScanDeltaHex, boolean tested) {
            this.id = id;
            this.kernelRelease = kernelRelease;
            this.builds = builds;
            this.panicOnOops = panicOnOops;
            this.vrScanDeltaHex = vrScanDeltaHex;
            this.tested = tested;
        }
    }

    /** 17.2.12.1 (current kernel). */
    private static final Profile NEW_PROFILE = new Profile(
            "new",
            "6.6.127-android15-8-g9219fdbf541a-ab16467006-4k",
            new String[]{"PD2405F_EX_A_17.2.12.1.W30"},
            0xffffffc08214a8b8L,
            "0xfffffffffff59540",
            true);

    /** 17.2.11.3 W20/W30 and 16.1.18.6 W30 share the same older kernel. */
    private static final Profile OLD_PROFILE = new Profile(
            "old",
            "6.6.127-android15-8-g94150e51ff28-ab16242081-4k",
            new String[]{
                    "PD2405F_EX_A_17.2.11.3.W20",
                    "PD2405F_EX_A_17.2.11.3.W30",
                    "PD2405F_EX_A_16.1.18.6.W30"
            },
            0xffffffc08214a8b8L,
            "0xfffffffffff59540",
            false);

    private static final Profile[] PROFILES = {NEW_PROFILE, OLD_PROFILE};

    private DeviceSupport() {}

    public static String kernelRelease() {
        String k = System.getProperty("os.version", "");
        return k == null ? "" : k;
    }

    private static boolean buildMatches(String build, String expected) {
        return build != null && (build.equals(expected) || build.startsWith(expected + "."));
    }

    private static Profile findByBuildAndKernel(String build, String kernel) {
        for (Profile p : PROFILES) {
            if (!p.kernelRelease.equals(kernel)) continue;
            for (String b : p.builds) {
                if (buildMatches(build, b)) return p;
            }
        }
        return null;
    }

    /** Matching kernel profile for the running kernel and build, or null. */
    public static Profile current() {
        return findByBuildAndKernel(Build.DISPLAY, kernelRelease());
    }

    public static boolean isSupportedBuild() {
        return current() != null;
    }

    public static boolean isSupported() {
        return EXPECTED_MODEL.equals(Build.MODEL) && current() != null;
    }

    public static String mismatchSummary() {
        return "model " + Build.MODEL + ", build " + Build.DISPLAY + ", kernel " + kernelRelease();
    }

    public static String supportedSummary() {
        return "PD2405F_EX_A_17.2.12.1.W30 (new kernel), "
                + "PD2405F_EX_A_17.2.11.3.W20/W30 and PD2405F_EX_A_16.1.18.6.W30 (old kernel)";
    }
}
