package com.pasoatrazo.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class AppLanguage(val tag: String) {
    SPANISH("es"),
    ENGLISH("en"),
}

/** Which side the primary tool cluster sits on, so the canvas stays reachable one-handed. */
@Serializable
enum class Handedness {
    RIGHT,
    LEFT,
}

@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SPANISH,
    val handedness: Handedness = Handedness.RIGHT,
    val onboardingCompleted: Boolean = false,
    val brush: BrushSpec = BrushSpec(),
    val showGuides: Boolean = true,
    val rotationEnabled: Boolean = false,
) {
    companion object {
        val Default = AppSettings()
    }
}
