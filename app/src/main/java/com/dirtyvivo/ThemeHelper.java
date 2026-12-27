package com.dirtyvivo;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** App theme selection: dark (default, optional AMOLED black) or light. */
public final class ThemeHelper {
    public static final String PREF_THEME = "theme_mode";   // "dark" or "light"
    public static final String PREF_AMOLED = "amoled";

    private ThemeHelper() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isLight(Context ctx) {
        return "light".equals(prefs(ctx).getString(PREF_THEME, "dark"));
    }

    public static boolean isAmoled(Context ctx) {
        return prefs(ctx).getBoolean(PREF_AMOLED, false);
    }

    public static void setLight(Context ctx, boolean light) {
        prefs(ctx).edit().putString(PREF_THEME, light ? "light" : "dark").apply();
    }

    public static void setAmoled(Context ctx, boolean amoled) {
        prefs(ctx).edit().putBoolean(PREF_AMOLED, amoled).apply();
    }

    public static Context wrap(Context base) {
        boolean light = isLight(base);
        try {
            Configuration conf = new Configuration(base.getResources().getConfiguration());
            int mode = light ? Configuration.UI_MODE_NIGHT_NO : Configuration.UI_MODE_NIGHT_YES;
            conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | mode;
            return base.createConfigurationContext(conf);
        } catch (Throwable t) {
            return base;
        }
    }
}
