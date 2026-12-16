package com.asiradnan.tasbihcounter.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class AppLanguageOption(
    val tag: String,
    val nativeName: String
)

object AppLocaleManager {
    private const val PREFS_NAME = "tasbiha_locale_prefs"
    private const val KEY_LANGUAGE_TAG = "language_tag"

    val supportedLanguages: List<AppLanguageOption> = listOf(
        AppLanguageOption("en", "English"),
        AppLanguageOption("ar", "العربية"),
        AppLanguageOption("bn", "বাংলা"),
        AppLanguageOption("id", "Bahasa Indonesia"),
        AppLanguageOption("ur", "اردو"),
        AppLanguageOption("tr", "Türkçe"),
        AppLanguageOption("ms", "Bahasa Melayu")
    )

    fun getCurrentLanguageTag(context: Context): String {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales == null || locales.isEmpty) "" else locales[0].language
        } else {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE_TAG, "")
                .orEmpty()
        }
        return normalizeTag(raw)
    }

    fun setLanguageTag(activity: Activity, tag: String) {
        val normalized = normalizeTag(tag)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = activity.getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales = if (normalized.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalized)
            }
        } else {
            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE_TAG, normalized)
                .apply()
            activity.recreate()
        }
    }

    /**
     * Applies stored locale on Android 10–12 (API 29–32).
     * On Android 13+, the framework LocaleManager handles this natively.
     */
    fun wrapBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE_TAG, "")
            .orEmpty()
        if (tag.isBlank()) return base

        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    private fun normalizeTag(tag: String): String = when (tag.lowercase(Locale.ROOT)) {
        "in" -> "id"
        else -> tag.lowercase(Locale.ROOT)
    }
}
