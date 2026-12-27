package com.dirtyvivo;

import android.os.Build;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hard build/profile gate. Every exploit static address, hooks_defend target
 * and kernel-module vermagic/symbol table is tied to an exact kernel profile.
 *
 * <p>Profiles are matched on model + exact build display + exact kernel release.
 * A profile marked {@code exploitReady == false} is recognized (so the UI can
 * show an explicit "port pending" state) but never allowed to run.</p>
 */
public final class DeviceSupport {
    /** Kept for compatibility with old logs/imports; profiles list their own models. */
    public static final String EXPECTED_MODEL = "V2413";

    public static final class Profile {
        public final String id;
        public final String displayName;
        public final String[] models;
        public final String kernelRelease;
        public final String[] builds;
        public final long panicOnOops;
        public final String vrScanDeltaHex;
        public final boolean tested;
        public final boolean exploitReady;
        public final String note;
        /** Backend id; currently only "vivo_exp" is implemented. */
        public final String backend;
        /** External payload map: asset name (e.g. "vivo_exp") -> expected SHA-256. */
        public final Map<String, String> payloads;

        Profile(String id, String displayName, String[] models, String kernelRelease,
                String[] builds, long panicOnOops, String vrScanDeltaHex,
                boolean tested, boolean exploitReady, String note) {
            this(id, displayName, models, kernelRelease, builds, panicOnOops, vrScanDeltaHex,
                    tested, exploitReady, note, "vivo_exp", Collections.<String, String>emptyMap());
        }

        Profile(String id, String displayName, String[] models, String kernelRelease,
                String[] builds, long panicOnOops, String vrScanDeltaHex,
                boolean tested, boolean exploitReady, String note,
                String backend, Map<String, String> payloads) {
            this.id = id;
            this.displayName = displayName;
            this.models = models;
            this.kernelRelease = kernelRelease;
            this.builds = builds;
            this.panicOnOops = panicOnOops;
            this.vrScanDeltaHex = vrScanDeltaHex;
            this.tested = tested;
            this.exploitReady = exploitReady;
            this.note = note == null ? "" : note;
            this.backend = backend == null || backend.isEmpty() ? "vivo_exp" : backend;
            Map<String, String> copy = new LinkedHashMap<>();
            if (payloads != null) copy.putAll(payloads);
            this.payloads = Collections.unmodifiableMap(copy);
        }
    }

    /** vivo X200 Pro (V2413), 17.2.12.1 (current kernel). */
    private static final Profile NEW_PROFILE = new Profile(
            "new",
            "vivo X200 Pro",
            new String[]{"V2413"},
            "6.6.127-android15-8-g9219fdbf541a-ab16467006-4k",
            new String[]{"PD2405F_EX_A_17.2.12.1.W30"},
            0xffffffc08214a8b8L,
            "0xfffffffffff59540",
            true, true, "");

    /** vivo X200 Pro (V2413), 17.2.11.3 W20/W30 and 16.1.18.6 W30 share the older kernel. */
    private static final Profile OLD_PROFILE = new Profile(
            "old",
            "vivo X200 Pro",
            new String[]{"V2413"},
            "6.6.127-android15-8-g94150e51ff28-ab16242081-4k",
            new String[]{
                    "PD2405F_EX_A_16.1.18.6.W30",
                    "PD2405F_EX_A_17.2.11.3.W20",
                    "PD2405F_EX_A_17.2.11.3.W30"
            },
            0xffffffc08214a8b8L,
            "0xfffffffffff59540",
            false, true, "");

    /**
     * vivo X300 Pro (PD2502F / V2502 series), 17.1.18.2.W20.
     *
     * <p>Kernel 6.12.58 (MT6993) is vulnerable to CVE-2026-99491, and Shark-en
     * has a verified V2562 chain on the same kernel release, but this PD2502F
     * build identity is NOT covered by that device gate (V2514 with the same
     * kernel release panicked in the V2562 engine). DirtyVivo still needs its
     * own exploit/LKM port and on-device validation, so this profile is
     * deliberately recognized but NOT executable.</p>
     */
    private static final Profile X300_PRO_PROFILE = new Profile(
            "x300pro",
            "vivo X300 Pro",
            new String[]{"V2502", "V2502A", "V2502W"},
            "6.12.58-android16-6-g09eda8c8505a-ab15950084-4k",
            new String[]{"PD2502F_EX_A_17.1.18.2.W20"},
            0L,
            "",
            false, false,
            "exploit/LKM port pending; reference: Shark-en v2562 chain");

    private static final Profile[] BUNDLED_PROFILES = {NEW_PROFILE, OLD_PROFILE, X300_PRO_PROFILE};
    private static volatile Profile[] PROFILES = BUNDLED_PROFILES;

    private DeviceSupport() {}

    public static String kernelRelease() {
        String k = System.getProperty("os.version", "");
        return k == null ? "" : k;
    }

    /** Bundled profiles (always available, even without any downloaded profile feed). */
    public static Profile[] bundledProfiles() {
        return BUNDLED_PROFILES.clone();
    }

    /** Replaces the active profile table (bundled + external/imported, already validated by ProfileStore). */
    public static void setProfiles(Profile[] profiles) {
        PROFILES = (profiles == null || profiles.length == 0) ? BUNDLED_PROFILES : profiles.clone();
    }

    public static Profile[] profiles() {
        return PROFILES.clone();
    }

    private static boolean buildMatches(String build, String expected) {
        return build != null && (build.equals(expected) || build.startsWith(expected + "."));
    }

    private static boolean modelMatches(Profile p, String model) {
        if (model == null) return false;
        for (String m : p.models) {
            if (m.equals(model)) return true;
        }
        return false;
    }

    private static Profile findByBuildAndKernel(String model, String build, String kernel) {
        for (Profile p : PROFILES) {
            if (!p.kernelRelease.equals(kernel)) continue;
            if (!modelMatches(p, model)) continue;
            for (String b : p.builds) {
                if (buildMatches(build, b)) return p;
            }
        }
        return null;
    }

    /** Matching kernel profile for the running model/build/kernel, or null. */
    public static Profile current() {
        return findByBuildAndKernel(Build.MODEL, Build.DISPLAY, kernelRelease());
    }

    public static boolean isSupportedBuild() {
        return current() != null;
    }

    /** A known profile whose exploit/LKM port is not ready yet. */
    public static boolean isPortPending() {
        Profile p = current();
        return p != null && !p.exploitReady;
    }

    /** True only when a profile matches AND its exploit/LKM port is ready. */
    public static boolean isSupported() {
        Profile p = current();
        return p != null && p.exploitReady;
    }

    public static String mismatchSummary() {
        return "model " + Build.MODEL + ", build " + Build.DISPLAY + ", kernel " + kernelRelease();
    }

    public static String supportedSummary() {
        return "vivo V2413 profiles new (tested) / old (untested); "
                + "vivo X300 Pro profile x300pro (recognized, port pending)";
    }
}
