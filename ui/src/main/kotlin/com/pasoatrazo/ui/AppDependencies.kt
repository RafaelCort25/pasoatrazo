package com.pasoatrazo.ui

import com.pasoatrazo.domain.repo.DrawingExporter
import com.pasoatrazo.domain.repo.DrawingRepository
import com.pasoatrazo.domain.repo.ImageExporter
import com.pasoatrazo.domain.repo.LessonRepository
import com.pasoatrazo.domain.repo.ProgressRepository
import com.pasoatrazo.domain.repo.SettingsRepository

/**
 * Everything the UI needs, supplied by the app module.
 *
 * A hand-written container instead of a DI framework: the graph is a dozen objects, and keeping it
 * explicit removes an annotation processor from the build and a dependency from the licence list.
 */
interface AppDependencies {
    val drawingRepository: DrawingRepository
    val lessonRepository: LessonRepository
    val progressRepository: ProgressRepository
    val settingsRepository: SettingsRepository
    val imageExporter: ImageExporter
    val drawingExporter: DrawingExporter

    val versionName: String

    /** Public downloads page, opened in the browser when the user asks for updates. */
    val releasesUrl: String
}
