package com.pasoatrazo.app

import android.content.Context
import androidx.room.Room
import com.pasoatrazo.data.db.PasoATrazoDatabase
import com.pasoatrazo.data.export.MediaStoreImageExporter
import com.pasoatrazo.data.lessons.AssetLessonRepository
import com.pasoatrazo.data.prefs.DataStoreSettingsRepository
import com.pasoatrazo.data.repo.RoomDrawingRepository
import com.pasoatrazo.data.repo.RoomProgressRepository
import com.pasoatrazo.domain.repo.DrawingExporter
import com.pasoatrazo.domain.repo.DrawingRepository
import com.pasoatrazo.domain.repo.ImageExporter
import com.pasoatrazo.domain.repo.LessonRepository
import com.pasoatrazo.domain.repo.ProgressRepository
import com.pasoatrazo.domain.repo.SettingsRepository
import com.pasoatrazo.ui.AppDependencies
import com.pasoatrazo.ui.export.CanvasDrawingExporter
import kotlinx.coroutines.Dispatchers
import java.io.File

/**
 * Manual dependency graph.
 *
 * Lazy so the database and DataStore files are only created when a screen actually needs them,
 * which keeps cold start fast on low-end devices.
 */
class AppContainer(private val context: Context) : AppDependencies {

    private val ioDispatcher = Dispatchers.IO

    private val database: PasoATrazoDatabase by lazy {
        // No destructive fallback: a schema change must ship an explicit migration instead of
        // silently deleting the user's drawings.
        Room.databaseBuilder(context, PasoATrazoDatabase::class.java, PasoATrazoDatabase.NAME)
            .build()
    }

    override val drawingRepository: DrawingRepository by lazy {
        RoomDrawingRepository(
            dao = database.drawings(),
            thumbnailDir = File(context.filesDir, "thumbnails"),
            ioDispatcher = ioDispatcher,
        )
    }

    override val lessonRepository: LessonRepository by lazy {
        AssetLessonRepository(context = context, ioDispatcher = ioDispatcher)
    }

    override val progressRepository: ProgressRepository by lazy {
        RoomProgressRepository(dao = database.progress(), ioDispatcher = ioDispatcher)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(context = context)
    }

    override val imageExporter: ImageExporter by lazy {
        MediaStoreImageExporter(
            context = context,
            ioDispatcher = ioDispatcher,
            authority = "${context.packageName}.fileprovider",
        )
    }

    override val drawingExporter: DrawingExporter = CanvasDrawingExporter()

    override val versionName: String by lazy {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }

    /**
     * Configured through `res/values/strings.xml` (`releases_url`) so a fork only edits one line.
     * It is opened in the browser by the user's explicit action; the app itself has no INTERNET
     * permission and never fetches this URL.
     */
    override val releasesUrl: String
        get() = context.getString(R.string.releases_url)
}
