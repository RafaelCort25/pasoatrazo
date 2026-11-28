package com.pasoatrazo.data.lessons

import android.content.Context
import com.pasoatrazo.domain.lesson.LessonFormatException
import com.pasoatrazo.domain.lesson.LessonParser
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.repo.LessonRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Lessons are bundled JSON files; there is no network path and no database.
 *
 * The whole catalogue is parsed once and cached. A single malformed file is reported through
 * [loadIssues] and skipped, so a bad lesson never breaks the app for the rest.
 */
class AssetLessonRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : LessonRepository {

    private var cache: List<Lesson>? = null
    private var issues: List<String> = emptyList()

    override suspend fun lessons(): List<Lesson> = withContext(ioDispatcher) {
        cache?.let { return@withContext it }
        val loaded = loadFromAssets()
        cache = loaded.first
        issues = loaded.second
        loaded.first
    }

    override suspend fun lesson(id: String): Lesson? = lessons().firstOrNull { it.id == id }

    override suspend fun loadIssues(): List<String> {
        lessons()
        return issues
    }

    private fun loadFromAssets(): Pair<List<Lesson>, List<String>> {
        val problems = mutableListOf<String>()
        val parsed = mutableListOf<Lesson>()

        val fileNames: List<String> = try {
            context.assets.list(ASSET_DIR).orEmpty().filter { it.endsWith(".json") }
        } catch (error: IOException) {
            problems += "No se pudo leer el catálogo de lecciones: ${error.message}"
            emptyList()
        }

        fileNames.sorted().forEach { fileName ->
            val raw = try {
                context.assets.open("$ASSET_DIR/$fileName").bufferedReader().use { it.readText() }
            } catch (error: IOException) {
                problems += "$fileName: no se pudo abrir (${error.message})"
                return@forEach
            }

            LessonParser.parse(raw, fileName)
                .onSuccess { parsed += it }
                .onFailure { error ->
                    val detail = (error as? LessonFormatException)
                        ?.errors?.joinToString("; ")
                        ?: error.message.orEmpty()
                    problems += detail.ifBlank { "$fileName: formato inválido" }
                }
        }

        val ordered = parsed.sortedWith(
            compareBy<Lesson> { it.level.ordinal }
                .thenBy { it.estimatedMinutes }
                .thenBy { it.title.es },
        )
        return ordered to problems
    }

    companion object {
        private const val ASSET_DIR = "lessons"

        val LEVEL_ORDER: List<LessonLevel> = listOf(
            LessonLevel.BEGINNER,
            LessonLevel.INTERMEDIATE,
            LessonLevel.ADVANCED,
        )
    }
}
