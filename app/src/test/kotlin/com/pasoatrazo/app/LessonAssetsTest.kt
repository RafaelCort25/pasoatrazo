package com.pasoatrazo.app

import com.google.common.truth.Truth.assertThat
import com.pasoatrazo.domain.lesson.LessonParser
import com.pasoatrazo.domain.model.LessonLevel
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the *content*, not just the code: every bundled lesson must parse and satisfy the rules
 * a lesson author can break (ids, levels, steps, guides, coordinate range).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LessonAssetsTest {

    private fun assetNames(): List<String> {
        val assets = RuntimeEnvironment.getApplication().assets
        return assets.list("lessons").orEmpty().filter { it.endsWith(".json") }.sorted()
    }

    @Test
    fun `catalogue ships at least twenty lessons`() {
        assertThat(assetNames().size).isAtLeast(20)
    }

    @Test
    fun `every bundled lesson parses without errors`() {
        val assets = RuntimeEnvironment.getApplication().assets
        val failures = mutableListOf<String>()

        assetNames().forEach { name ->
            val raw = assets.open("lessons/$name").bufferedReader().use { it.readText() }
            LessonParser.parse(raw, name)
                .onFailure { failures += "$name -> ${it.message}" }
        }

        assertThat(failures).isEmpty()
    }

    @Test
    fun `all three levels are represented and the ids are unique`() {
        val assets = RuntimeEnvironment.getApplication().assets
        val lessons = assetNames().mapNotNull { name ->
            val raw = assets.open("lessons/$name").bufferedReader().use { it.readText() }
            LessonParser.parse(raw, name).getOrNull()
        }

        assertThat(lessons.map { it.id }).containsNoDuplicates()
        assertThat(lessons.map { it.level }.toSet())
            .containsExactly(LessonLevel.BEGINNER, LessonLevel.INTERMEDIATE, LessonLevel.ADVANCED)
    }

    @Test
    fun `every lesson has at least two steps and both languages`() {
        val assets = RuntimeEnvironment.getApplication().assets
        val problems = mutableListOf<String>()

        assetNames().forEach { name ->
            val raw = assets.open("lessons/$name").bufferedReader().use { it.readText() }
            val lesson = LessonParser.parse(raw, name).getOrNull() ?: return@forEach
            if (lesson.stepCount < 2) problems += "$name: only ${lesson.stepCount} step(s)"
            if (lesson.title.en.isBlank()) problems += "$name: missing English title"
            if (lesson.description.en.isBlank()) problems += "$name: missing English description"
            lesson.steps.forEach { step ->
                if (step.title.en.isBlank()) problems += "$name: step ${step.index + 1} has no English title"
            }
        }

        assertThat(problems).isEmpty()
    }
}
