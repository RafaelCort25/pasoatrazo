package com.pasoatrazo.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pasoatrazo.domain.model.AppLanguage
import com.pasoatrazo.domain.model.AppSettings
import com.pasoatrazo.domain.model.Handedness
import com.pasoatrazo.domain.model.ThemeMode
import com.pasoatrazo.ui.AppDependencies
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings.Default,
    val versionName: String = "",
    val releasesUrl: String = "",
    val loading: Boolean = true,
)

class SettingsViewModel(
    private val deps: AppDependencies,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = deps.settingsRepository.observeSettings()
        .map {
            SettingsUiState(
                settings = it,
                versionName = deps.versionName,
                releasesUrl = deps.releasesUrl,
                loading = false,
            )
        }
        .catch { emit(SettingsUiState(versionName = deps.versionName, releasesUrl = deps.releasesUrl, loading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(mode: ThemeMode) = update { it.copy(theme = mode) }

    fun setLanguage(language: AppLanguage) = update { it.copy(language = language) }

    fun setHandedness(handedness: Handedness) = update { it.copy(handedness = handedness) }

    fun setShowGuides(show: Boolean) = update { it.copy(showGuides = show) }

    fun setRotation(enabled: Boolean) = update { it.copy(rotationEnabled = enabled) }

    fun completeOnboarding() = update { it.copy(onboardingCompleted = true) }

    fun resetProgress() {
        viewModelScope.launch { runCatching { deps.progressRepository.resetProgress() } }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { runCatching { deps.settingsRepository.update(transform) } }
    }
}
