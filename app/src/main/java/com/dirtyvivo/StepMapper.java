package com.dirtyvivo;

/** Maps RootFlow log markers to localized step labels and progress percentages. */
public final class StepMapper {
    private StepMapper() {}

    /** Returns a string resource id for the last step/result marker in {@code s}, or 0. */
    public static int resForLog(String s) {
        if (s == null) return 0;
        int res = 0;
        for (String raw : s.split("\n")) {
            String l = raw.trim();
            // flow.log lines are prefixed by RootFlow.flog() with "HH:mm:ss.SSS ".
            // Strip that timestamp so the same mapper works for live service
            // callbacks and for the log tail read from files/flow.log.
            l = l.replaceFirst("^\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\s+", "");
            int r = resForLine(l);
            if (r != 0) res = r;
        }
        return res;
    }

    private static int resForLine(String l) {
        if (l.startsWith("=== start run") || l.startsWith("=== Run started")) return R.string.step_working;
        if (l.startsWith("--- step 1b")) return R.string.step_1b;
        if (l.startsWith("--- step 1")) return R.string.step_1;
        if (l.startsWith("--- step 2")) return R.string.step_2;
        if (l.startsWith("--- step 3")) return R.string.step_3;
        if (l.startsWith("--- step 4")) return R.string.step_4;
        if (l.startsWith("--- step 5")) return R.string.step_5;
        if (l.startsWith("--- step 6")) return R.string.step_6;
        if (l.startsWith("--- step 7")) return R.string.step_7;
        if (l.startsWith("--- step 8")) return R.string.step_8;
        if (l.startsWith("--- repair mode")) return R.string.step_7;
        if (l.startsWith("--- repair step")) return R.string.step_8;
        if (l.startsWith("--- verification")) return R.string.step_verify;
        if (l.startsWith("DONE:")) return R.string.step_done;
        if (l.startsWith("ERROR:") || l.startsWith("EXCEPTION:")) return R.string.step_failed;
        return 0;
    }

    /** Progress percent (0..100) for a step resource, or -1 to keep the current value. */
    public static int percentForRes(int res) {
        if (res == R.string.step_working) return 0;
        if (res == R.string.step_1) return 10;
        if (res == R.string.step_1b) return 20;
        if (res == R.string.step_2) return 30;
        if (res == R.string.step_3) return 40;
        if (res == R.string.step_4) return 55;
        if (res == R.string.step_5) return 70;
        if (res == R.string.step_6) return 80;
        if (res == R.string.step_7) return 90;
        if (res == R.string.step_8) return 96;
        if (res == R.string.step_verify) return 98;
        if (res == R.string.step_done) return 100;
        return -1;
    }
}
