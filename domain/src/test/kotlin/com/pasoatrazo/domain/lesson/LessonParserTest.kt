package com.pasoatrazo.domain.lesson

import com.google.common.truth.Truth.assertThat
import com.pasoatrazo.domain.model.GuideRole
import com.pasoatrazo.domain.model.LessonLevel
import org.junit.Test

class LessonParserTest {

    private val validLesson = """
        {
          "schemaVersion": 1,
          "id": "gato-simple",
          "title": { "es": "Gato simple", "en": "Simple cat" },
          "description": { "es": "Un gato en tres pasos", "en": "A cat in three steps" },
          "level": "beginner",
          "estimatedMinutes": 6,
          "tags": ["animales", "  ", "formas"],
          "steps": [
            {
              "title": { "es": "Cabeza", "en": "Head" },
              "hint": { "es": "Un círculo", "en": "A circle" },
              "guides": [
                {
                  "points": [{"x":0.2,"y":0.3},{"x":0.5,"y":0.2},{"x":0.8,"y":0.3},{"x":0.5,"y":0.7}],
                  "closed": true,
                  "width": 0.008,
                  "role": "accent"
                }
              ]
            },
            {
              "title": { "es": "Orejas" },
              "guides": [
                {
                  "points": [{"x":0.3,"y":0.2},{"x":0.35,"y":0.05}],
                  "role": "detail"
                },
                {
                  "points": [{"x":0.7,"y":0.2},{"x":0.65,"y":0.05}]
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `valid lesson is parsed with both languages`() {
        val lesson = LessonParser.parse(validLesson, "gato.json").getOrThrow()

        assertThat(lesson.id).isEqualTo("gato-simple")
        assertThat(lesson.title.forLanguage("es")).isEqualTo("Gato simple")
        assertThat(lesson.title.forLanguage("en")).isEqualTo("Simple cat")
        assertThat(lesson.level).isEqualTo(LessonLevel.BEGINNER)
        assertThat(lesson.estimatedMinutes).isEqualTo(6)
        assertThat(lesson.stepCount).isEqualTo(2)
        assertThat(lesson.steps[0].guides[0].closed).isTrue()
        assertThat(lesson.steps[0].guides[0].role).isEqualTo(GuideRole.ACCENT)
        assertThat(lesson.steps[1].guides[1].role).isEqualTo(GuideRole.MAIN)
    }

    @Test
    fun `blank tags are dropped`() {
        val lesson = LessonParser.parse(validLesson).getOrThrow()

        assertThat(lesson.tags).containsExactly("animales", "formas").inOrder()
    }

    @Test
    fun `missing english text falls back to spanish`() {
        val lesson = LessonParser.parse(validLesson).getOrThrow()

        assertThat(lesson.steps[1].title.forLanguage("en")).isEqualTo("Orejas")
    }

    @Test
    fun `steps are indexed in file order`() {
        val lesson = LessonParser.parse(validLesson).getOrThrow()

        assertThat(lesson.steps.map { it.index }).containsExactly(0, 1).inOrder()
    }

    @Test
    fun `invalid json fails with a readable message instead of throwing out of parse`() {
        val result = LessonParser.parse("{ not json ", "roto.json")

        assertThat(result.isFailure).isTrue()
        val message = result.exceptionOrNull()!!.message.orEmpty()
        assertThat(message).contains("roto.json")
    }

    @Test
    fun `lesson without steps is rejected`() {
        val broken = """{"id":"sin-pasos","title":{"es":"Sin pasos"},"steps":[]}"""

        val result = LessonParser.parse(broken, "sin-pasos.json")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()!!.message).contains("no tiene pasos")
    }

    @Test
    fun `lesson id with spaces or capitals is rejected`() {
        val broken = """{"id":"Gato Simple","title":{"es":"x"},"steps":[{"guides":[{"points":[{"x":0,"y":0},{"x":1,"y":1}]}]}]}"""

        val result = LessonParser.parse(broken, "id.json")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()!!.message).contains("inválido")
    }

    @Test
    fun `step without guides is rejected`() {
        val broken = """{"id":"sin-guias","title":{"es":"x"},"steps":[{"title":{"es":"paso"}}]}"""

        val result = LessonParser.parse(broken, "sin-guias.json")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()!!.message).contains("no tiene guías")
    }

    @Test
    fun `guide with a single point is rejected`() {
        val broken = """{"id":"un-punto","title":{"es":"x"},"steps":[{"guides":[{"points":[{"x":0.5,"y":0.5}]}]}]}"""

        val result = LessonParser.parse(broken, "un-punto.json")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()!!.message).contains("al menos 2 puntos")
    }

    @Test
    fun `out of range coordinates are clamped instead of rejected`() {
        val lesson = """
            {"id":"fuera-rango","title":{"es":"x"},"steps":[{"title":{"es":"paso"},"guides":[{"points":[{"x":-3,"y":0},{"x":9,"y":2}]}]}]}
        """.trimIndent()

        val parsed = LessonParser.parse(lesson).getOrThrow()
        val points = parsed.steps[0].guides[0].points

        assertThat(points[0].x).isEqualTo(0f)
        assertThat(points[1].x).isEqualTo(1f)
        assertThat(points[1].y).isEqualTo(1f)
    }

    @Test
    fun `unknown level falls back to beginner and unknown role to main`() {
        val lesson = """
            {"id":"nivel-raro","title":{"es":"x"},"level":"expert","steps":[{"title":{"es":"paso"},"guides":[{"points":[{"x":0,"y":0},{"x":1,"y":1}],"role":"sparkle"}]}]}
        """.trimIndent()

        val parsed = LessonParser.parse(lesson).getOrThrow()

        assertThat(parsed.level).isEqualTo(LessonLevel.BEGINNER)
        assertThat(parsed.steps[0].guides[0].role).isEqualTo(GuideRole.MAIN)
    }

    @Test
    fun `unsupported schema version is rejected`() {
        val lesson = """{"schemaVersion":99,"id":"futuro","title":{"es":"x"},"steps":[{"guides":[{"points":[{"x":0,"y":0},{"x":1,"y":1}]}]}]}"""

        val result = LessonParser.parse(lesson)

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()!!.message).contains("schemaVersion")
    }
}
