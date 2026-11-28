package com.pasoatrazo.domain.model

import kotlinx.serialization.Serializable

/** Text in the two languages the app ships with. Spanish is the source language. */
@Serializable
data class LocalizedText(
    val es: String,
    val en: String = "",
) {
    fun forLanguage(languageTag: String): String =
        if (languageTag.startsWith("en", ignoreCase = true) && en.isNotBlank()) en else es

    fun isBlank(): Boolean = es.isBlank() && en.isBlank()
}

@Serializable
enum class LessonLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
}

/** Visual weight of a guide line so steps can point at the important part. */
@Serializable
enum class GuideRole {
    MAIN,
    ACCENT,
    DETAIL,
}

/** A guide point in normalised canvas space: 0..1 on both axes. */
@Serializable
data class GuidePoint(
    val x: Float,
    val y: Float,
)

/**
 * One guide line of a step. [widthFraction] is relative to the canvas' smallest side so a
 * lesson looks the same on a phone and on a tablet.
 */
@Serializable
data class GuidePath(
    val points: List<GuidePoint>,
    val closed: Boolean = false,
    val widthFraction: Float = DEFAULT_WIDTH_FRACTION,
    val role: GuideRole = GuideRole.MAIN,
) {
    companion object {
        const val DEFAULT_WIDTH_FRACTION = 0.006f
    }
}

@Serializable
data class LessonStep(
    val index: Int,
    val title: LocalizedText,
    val hint: LocalizedText? = null,
    val guides: List<GuidePath> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val level: LessonLevel,
    val estimatedMinutes: Int = 5,
    val tags: List<String> = emptyList(),
    val steps: List<LessonStep> = emptyList(),
) {
    val stepCount: Int get() = steps.size

    fun stepAt(index: Int): LessonStep? = steps.getOrNull(index)
}
