package com.dirtyvivo;

/** Pure matching helpers shared by DeviceSupport, Preflight and unit tests. */
public final class ProfileMatch {
    private ProfileMatch() {}

    /** Exact build display match, or expected build followed by a dot (e.g. ".V000L1"). */
    public static boolean buildMatches(String build, String expected) {
        return build != null && expected != null
                && (build.equals(expected) || build.startsWith(expected + "."));
    }

    public static boolean modelMatches(String[] models, String model) {
        if (models == null || model == null) return false;
        for (String m : models) {
            if (model.equals(m)) return true;
        }
        return false;
    }
}
