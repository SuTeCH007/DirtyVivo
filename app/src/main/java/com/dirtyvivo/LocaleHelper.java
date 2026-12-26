package com.dirtyvivo;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

/** App language selection: follows the system by default, or one of the bundled locales. */
public final class LocaleHelper {
    public static final String PREF_LANG = "app_lang";
    /** "" = system default; otherwise a language tag also listed in SUPPORTED_TAGS. */
    public static final String[] SUPPORTED_TAGS = {"en", "de", "es", "zh", "fr", "pt", "ru"};
    public static final String[] LANGUAGE_NAMES = {
            "English", "Deutsch", "Español", "中文 (简体)", "Français", "Português", "Русский"
    };

    private LocaleHelper() {}

    public static String getLanguage(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        String code = sp.getString(PREF_LANG, "");
        return code == null ? "" : code;
    }

    public static void setLanguage(Context ctx, String code) {
        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(PREF_LANG, code == null ? "" : code).apply();
    }

    public static Locale localeFor(String code) {
        if ("zh".equals(code)) return Locale.SIMPLIFIED_CHINESE;
        if ("pt".equals(code)) return new Locale("pt", "BR");
        if ("en".equals(code)) return Locale.ENGLISH;
        if (code != null && !code.isEmpty()) {
            try {
                return Locale.forLanguageTag(code);
            } catch (Throwable ignored) {
            }
        }
        return Locale.getDefault();
    }

    public static Context wrap(Context base) {
        String code = getLanguage(base);
        if (code.isEmpty()) {
            try {
                Locale sys = base.getResources().getConfiguration().getLocales().get(0);
                if (sys != null) Locale.setDefault(sys);
            } catch (Throwable ignored) {
            }
            return base;
        }
        try {
            Locale locale = localeFor(code);
            Locale.setDefault(locale);
            Configuration conf = new Configuration(base.getResources().getConfiguration());
            conf.setLocales(new LocaleList(locale));
            return base.createConfigurationContext(conf);
        } catch (Throwable t) {
            return base;
        }
    }

    /** Index of the current selection in the dialog list: 0 = system, then SUPPORTED_TAGS. */
    public static int dialogIndex(Context ctx) {
        String code = getLanguage(ctx);
        for (int i = 0; i < SUPPORTED_TAGS.length; i++) {
            if (SUPPORTED_TAGS[i].equals(code)) return i + 1;
        }
        return 0;
    }

    public static String codeAtDialogIndex(int index) {
        if (index <= 0 || index > SUPPORTED_TAGS.length) return "";
        return SUPPORTED_TAGS[index - 1];
    }
}
