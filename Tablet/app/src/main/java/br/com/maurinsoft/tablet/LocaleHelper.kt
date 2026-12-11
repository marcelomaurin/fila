package br.com.maurinsoft.tablet

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Idiomas suportados (os mesmos 10 do Fila), portugues como padrao. */
object LocaleHelper {
    val LANG_CODES = arrayOf("pt", "en", "es", "ar", "hi", "de", "fr", "ru", "ja", "zh")
    val LANG_NAMES = arrayOf(
        "Português (Brasil)", "English", "Español", "العربية", "हिन्दी",
        "Deutsch", "Français", "Русский", "日本語", "简体中文"
    )

    fun normalizeCode(code: String?): String {
        val c = code?.trim()?.lowercase(Locale.ROOT) ?: return "pt"
        return if (c in LANG_CODES) c else "pt"
    }

    fun indexForCode(code: String?): Int = LANG_CODES.indexOf(normalizeCode(code)).coerceAtLeast(0)

    private fun localeFor(code: String): Locale = when (val c = normalizeCode(code)) {
        "pt" -> Locale("pt", "BR")
        "zh" -> Locale.SIMPLIFIED_CHINESE
        else -> Locale(c)
    }

    fun wrap(context: Context): Context {
        val locale = localeFor(AppPreferences(context).language)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
