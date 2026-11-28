package com.pasoatrazo.domain.lesson

import com.pasoatrazo.domain.model.GuidePath
import com.pasoatrazo.domain.model.GuidePoint
import com.pasoatrazo.domain.model.GuideRole
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonStep
import com.pasoatrazo.domain.model.LocalizedText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Thrown only from the strict entry point; [LessonParser.parse] never throws. */
class LessonFormatException(val errors: List<String>) :
    IllegalArgumentException(errors.joinToString("; "))

/**
 * Wire format of each lesson file under `assets/lessons/`.
 *
 * The DTOs are deliberately separate from the domain model: the file format is a contract with
 * lesson authors, and it must be able to evolve (or break) without changing domain classes.
 */
@Serializable
internal data class LessonDto(
    val schemaVersion: Int = 1,
    val id: String = "",
    val title: TextDto? = null,
    val description: TextDto? = null,
    val level: String = "beginner",
    val estimatedMinutes: Int = 5,
    val tags: List<String> = emptyList(),
    val steps: List<StepDto> = emptyList(),
)

@Serializable
internal data class TextDto(
    val es: String = "",
    val en: String = "",
)

@Serializable
internal data class StepDto(
    val title: TextDto? = null,
    val hint: TextDto? = null,
    val guides: List<GuideDto> = emptyList(),
)

@Serializable
internal data class GuideDto(
    val points: List<PointDto> = emptyList(),
    val closed: Boolean = false,
    val width: Float = GuidePath.DEFAULT_WIDTH_FRACTION,
    val role: String = "main",
)

@Serializable
internal data class PointDto(
    val x: Float = 0f,
    val y: Float = 0f,
    val p: Float = 1f,
)

/**
 * Parses and validates lesson files.
 *
 * A malformed lesson must never crash the app: callers get a [Result] and the lesson list keeps
 * working, with the broken file reported through [com.pasoatrazo.domain.repo.LessonRepository.loadIssues].
 */
object LessonParser {

    const val SUPPORTED_SCHEMA_VERSION = 1

    private val idPattern = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = true
        explicitNulls = false
    }

    fun parse(raw: String, sourceName: String = "lesson"): Result<Lesson> =
        runCatching { parseOrThrow(raw, sourceName) }

    fun parseOrThrow(raw: String, sourceName: String): Lesson {
        val dto = try {
            json.decodeFromString(LessonDto.serializer(), raw)
        } catch (error: Exception) {
            throw LessonFormatException(
                listOf("$sourceName: JSON inválido (${error.message ?: error::class.simpleName})"),
            )
        }
        return validate(dto, sourceName)
    }

    internal fun validate(dto: LessonDto, sourceName: String): Lesson {
        val errors = mutableListOf<String>()

        if (dto.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            errors += "$sourceName: schemaVersion ${dto.schemaVersion} no soportada (usa $SUPPORTED_SCHEMA_VERSION)"
        }
        if (!idPattern.matches(dto.id)) {
            errors += "$sourceName: id '${dto.id}' inválido (minúsculas, números y guiones)"
        }
        val title = dto.title ?: TextDto()
        if (title.es.isBlank()) {
            errors += "$sourceName: falta title.es"
        }
        if (dto.steps.isEmpty()) {
            errors += "$sourceName: la lección no tiene pasos"
        }

        val level = parseLevel(dto.level)
        val steps = ArrayList<LessonStep>(dto.steps.size)

        dto.steps.forEachIndexed { stepIndex, step ->
            val stepLabel = "$sourceName paso ${stepIndex + 1}"
            val stepTitle = step.title ?: TextDto()
            if (stepTitle.es.isBlank()) {
                errors += "$stepLabel: falta title.es"
            }
            if (step.guides.isEmpty()) {
                errors += "$stepLabel: no tiene guías"
            }

            val guides = ArrayList<GuidePath>(step.guides.size)
            step.guides.forEachIndexed { guideIndex, guide ->
                val guideLabel = "$stepLabel guía ${guideIndex + 1}"
                if (guide.points.size < 2) {
                    errors += "$guideLabel: necesita al menos 2 puntos"
                }
                if (guide.closed && guide.points.size < 3) {
                    errors += "$guideLabel: una guía cerrada necesita 3 puntos o más"
                }
                guides += GuidePath(
                    points = guide.points.map { point ->
                        GuidePoint(x = point.x.coerceIn(0f, 1f), y = point.y.coerceIn(0f, 1f))
                    },
                    closed = guide.closed,
                    widthFraction = guide.width.coerceIn(0.001f, 0.05f),
                    role = parseRole(guide.role),
                )
            }

            steps += LessonStep(
                index = stepIndex,
                title = LocalizedText(stepTitle.es, stepTitle.en),
                hint = step.hint?.let { LocalizedText(it.es, it.en) },
                guides = guides,
            )
        }

        if (errors.isNotEmpty()) throw LessonFormatException(errors)

        val description = dto.description ?: TextDto()

        return Lesson(
            id = dto.id,
            title = LocalizedText(title.es, title.en),
            description = LocalizedText(description.es, description.en),
            level = level,
            estimatedMinutes = dto.estimatedMinutes.coerceIn(1, 120),
            tags = dto.tags.map { it.trim() }.filter { it.isNotEmpty() },
            steps = steps,
        )
    }

    private fun parseLevel(raw: String): LessonLevel = when (raw.trim().lowercase()) {
        "intermediate", "medio", "intermedio" -> LessonLevel.INTERMEDIATE
        "advanced", "avanzado" -> LessonLevel.ADVANCED
        else -> LessonLevel.BEGINNER
    }

    private fun parseRole(raw: String): GuideRole = when (raw.trim().lowercase()) {
        "accent", "acento" -> GuideRole.ACCENT
        "detail", "detalle" -> GuideRole.DETAIL
        else -> GuideRole.MAIN
    }
}
