package com.pasoatrazo.app

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import java.util.Locale

/**
 * Language selection has to be known *before* the activity builds its resources, which rules out
 * the asynchronous DataStore. The tag is mirrored here (a few bytes) and the activity is recreated
 * when the user changes language, so the whole resource system switches language correctly.
 */
object LocalePreference {

    private const val PREFS = "locale"
    private const val KEY = "language"
    private const val DEFAULT_TAG = "es"

    fun storedTag(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, DEFAULT_TAG) ?: DEFAULT_TAG

    /** Returns true when the stored tag changed, which means the activity must be recreated. */
    fun persist(context: Context, tag: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY, DEFAULT_TAG) == tag) return false
        prefs.edit { putString(KEY, tag) }
        return true
    }

    fun wrap(base: Context): Context {
        val tag = storedTag(base)
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }
}