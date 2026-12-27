package com.dirtyvivo;

/** Version string comparison, shared by update check and unit tests. */
public final class VersionUtil {
    private VersionUtil() {}

    /** Compares dotted numeric versions, ignoring a leading v/V. */
    public static int compareVersions(String a, String b) {
        String[] pa = (a == null ? "" : a).replaceAll("^[vV]", "").split("[^0-9]+");
        String[] pb = (b == null ? "" : b).replaceAll("^[vV]", "").split("[^0-9]+");
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int x = 0, y = 0;
            try { x = i < pa.length && !pa[i].isEmpty() ? Integer.parseInt(pa[i]) : 0; } catch (Throwable ignored) {}
            try { y = i < pb.length && !pb[i].isEmpty() ? Integer.parseInt(pb[i]) : 0; } catch (Throwable ignored) {}
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }
}
