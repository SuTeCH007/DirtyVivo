package com.dirtyvivo;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Discovers installed SU managers that ship libksud.so and stages ksud from
 * the selected manager's own APK, like DirtyFrag/DFRoot. This avoids pinning
 * DirtyVivo to one manager version.
 */
public final class SuManager {
    public static final String PREF_MANAGER = "su_manager";
    private static final String PREFERRED = "com.rifsxd.ksunext";
    public static final String OFFICIAL_PACKAGE = "me.weishu.kernelsu";
    public static final String NEXT_PACKAGE = "com.rifsxd.ksunext";

    /** Known manager packages: tested or expected to match one of the bundled LKMs. */
    public static boolean isKnownManager(String pkg) {
        return OFFICIAL_PACKAGE.equals(pkg) || NEXT_PACKAGE.equals(pkg);
    }

    public static boolean usesOfficialLkm(String pkg) {
        return OFFICIAL_PACKAGE.equals(pkg);
    }

    /** ksloader KSU_LKM value: "ksu" for official KernelSU, "next" otherwise. */
    public static String lkmTypeId(String pkg) {
        return usesOfficialLkm(pkg) ? "ksu" : "next";
    }

    public static final class Entry {
        public final String packageName;
        public final String label;
        public final String libPath;

        public Entry(String packageName, String label, String libPath) {
            this.packageName = packageName;
            this.label = label;
            this.libPath = libPath;
        }
    }

    private SuManager() {}

    public static List<Entry> scan(Context ctx) {
        List<Entry> out = new ArrayList<>();
        PackageManager pm = ctx.getPackageManager();
        try {
            for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                if (ai.packageName.equals(ctx.getPackageName())) continue;
                if (ai.nativeLibraryDir == null) continue;
                File lib = new File(ai.nativeLibraryDir, "libksud.so");
                if (!lib.isFile() || !lib.canRead()) continue;
                CharSequence label = pm.getApplicationLabel(ai);
                out.add(new Entry(ai.packageName, label == null ? ai.packageName : label.toString(),
                        lib.getAbsolutePath()));
            }
        } catch (Throwable ignored) {
        }
        Collections.sort(out, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return out;
    }

    public static String savedPackage(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        String p = sp.getString(PREF_MANAGER, "");
        return p == null ? "" : p;
    }

    public static void setSelectedPackage(Context ctx, String pkg) {
        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(PREF_MANAGER, pkg == null ? "" : pkg).apply();
    }

    /** Saved selection if still installed, otherwise the preferred manager, otherwise the first one. */
    public static Entry selected(Context ctx) {
        List<Entry> list = scan(ctx);
        if (list.isEmpty()) return null;
        String saved = savedPackage(ctx);
        for (Entry e : list) {
            if (e.packageName.equals(saved)) return e;
        }
        for (Entry e : list) {
            if (e.packageName.equals(PREFERRED)) {
                setSelectedPackage(ctx, e.packageName);
                return e;
            }
        }
        Entry first = list.get(0);
        setSelectedPackage(ctx, first.packageName);
        return first;
    }
}
