package com.pasoatrazo.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pasoatrazo.domain.model.AppLanguage
import com.pasoatrazo.domain.model.AppSettings
import com.pasoatrazo.domain.model.BrushSpec
import com.pasoatrazo.domain.model.BrushType
import com.pasoatrazo.domain.model.Handedness
import com.pasoatrazo.domain.model.ThemeMode
import com.pasoatrazo.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Preferences are stored as flat primitives with stable keys: adding a field later is a default
 * value away, and a corrupt read falls back to defaults instead of crashing the app.
 */
class DataStoreSettingsRepository(
    private val context: Context,
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> =
        context.settingsDataStore.data
            .catch { error ->
                if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error
            }
            .map { prefs -> prefs.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = observeSettings().first()
        val updated = transform(current)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME] = updated.theme.name
            prefs[Keys.LANGUAGE] = updated.language.tag
            prefs[Keys.HANDEDNESS] = updated.handedness.name
            prefs[Keys.ONBOARDING] = updated.onboardingCompleted
            prefs[Keys.SHOW_GUIDES] = updated.showGuides
            prefs[Keys.ROTATION] = updated.rotationEnabled
            prefs[Keys.BRUSH_TYPE] = updated.brush.type.name
            prefs[Keys.BRUSH_COLOR] = updated.brush.colorArgb
            prefs[Keys.BRUSH_WIDTH] = updated.brush.widthPx
            prefs[Keys.BRUSH_OPACITY] = updated.brush.opacity
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings.Default
        return AppSettings(
            theme = enumOrNull<ThemeMode>(this[Keys.THEME]) ?: defaults.theme,
            language = when (this[Keys.LANGUAGE]) {
                AppLanguage.ENGLISH.tag -> AppLanguage.ENGLISH
                AppLanguage.SPANISH.tag -> AppLanguage.SPANISH
                else -> defaults.language
            },
            handedness = enumOrNull<Handedness>(this[Keys.HANDEDNESS]) ?: defaults.handedness,
            onboardingCompleted = this[Keys.ONBOARDING] ?: defaults.onboardingCompleted,
            showGuides = this[Keys.SHOW_GUIDES] ?: defaults.showGuides,
            rotationEnabled = this[Keys.ROTATION] ?: defaults.rotationEnabled,
            brush = BrushSpec(
                type = enumOrNull<BrushType>(this[Keys.BRUSH_TYPE]) ?: defaults.brush.type,
                colorArgb = this[Keys.BRUSH_COLOR] ?: defaults.brush.colorArgb,
                widthPx = this[Keys.BRUSH_WIDTH] ?: defaults.brush.widthPx,
                opacity = this[Keys.BRUSH_OPACITY] ?: defaults.brush.opacity,
            ).sanitized(),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrNull(raw: String?): T? =
        raw?.let { value -> enumValues<T>().firstOrNull { it.name == value } }

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
        val HANDEDNESS = stringPreferencesKey("handedness")
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val SHOW_GUIDES = booleanPreferencesKey("show_guides")
        val ROTATION = booleanPreferencesKey("rotation_enabled")
        val BRUSH_TYPE = stringPreferencesKey("brush_type")
        val BRUSH_COLOR = intPreferencesKey("brush_color")
        val BRUSH_WIDTH = floatPreferencesKey("brush_width")
        val BRUSH_OPACITY = floatPreferencesKey("brush_opacity")
    }
}
