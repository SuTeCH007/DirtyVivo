package com.dirtyvivo;

/** Maps RootFlow log markers to localized step labels. */
public final class StepMapper {
    private StepMapper() {}

    /** Returns a string resource id for the last step/result marker in {@code s}, or 0. */
    public static int resForLog(String s) {
        if (s == null) return 0;
        int res = 0;
        for (String raw : s.split("\n")) {
            String l = raw.trim();
            int r = resForLine(l);
            if (r != 0) res = r;
        }
        return res;
    }

    private static int resForLine(String l) {
        if (l.startsWith("--- step 1b")) return R.string.step_1b;
        if (l.startsWith("--- step 1")) return R.string.step_1;
        if (l.startsWith("--- step 2")) return R.string.step_2;
        if (l.startsWith("--- step 3")) return R.string.step_3;
        if (l.startsWith("--- step 4")) return R.string.step_4;
        if (l.startsWith("--- step 5")) return R.string.step_5;
        if (l.startsWith("--- step 6")) return R.string.step_6;
        if (l.startsWith("--- step 7")) return R.string.step_7;
        if (l.startsWith("--- step 8")) return R.string.step_8;
        if (l.startsWith("--- verification")) return R.string.step_verify;
        if (l.startsWith("DONE:")) return R.string.step_done;
        if (l.startsWith("ERROR:") || l.startsWith("EXCEPTION:")) return R.string.step_failed;
        return 0;
    }
}
