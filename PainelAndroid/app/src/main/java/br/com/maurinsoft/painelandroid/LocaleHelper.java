package br.com.maurinsoft.painelandroid;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

public final class LocaleHelper {
    public static final String[] LANG_CODES = {
            "pt", "en", "es", "ar", "hi", "de", "fr", "ru", "ja", "zh"
    };

    public static final String[] LANG_NAMES = {
            "Português (Brasil)",
            "English",
            "Español",
            "العربية",
            "हिन्दी",
            "Deutsch",
            "Français",
            "Русский",
            "日本語",
            "简体中文"
    };

    private LocaleHelper() {
    }

    public static String normalizeCode(String code) {
        if (code == null) return "pt";
        String c = code.trim().toLowerCase(Locale.ROOT);
        for (String supported : LANG_CODES) {
            if (supported.equals(c)) return supported;
        }
        return "pt";
    }

    public static int indexForCode(String code) {
        String norm = normalizeCode(code);
        for (int i = 0; i < LANG_CODES.length; i++) {
            if (LANG_CODES[i].equals(norm)) return i;
        }
        return 0;
    }

    public static Locale getLocale(String code) {
        String norm = normalizeCode(code);
        switch (norm) {
            case "pt": return new Locale("pt", "BR");
            case "zh": return Locale.SIMPLIFIED_CHINESE;
            default:   return new Locale(norm);
        }
    }

    public static Context wrap(Context context) {
        AppPreferences prefs = new AppPreferences(context);
        Locale locale = getLocale(prefs.getLanguage());
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        return context.createConfigurationContext(config);
    }
}
