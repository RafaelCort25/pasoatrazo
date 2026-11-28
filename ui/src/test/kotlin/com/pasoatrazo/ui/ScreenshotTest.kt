package com.pasoatrazo.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.domain.model.LessonStep
import com.pasoatrazo.domain.model.LocalizedText
import com.pasoatrazo.domain.repo.DrawingSummary
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.screens.EditorScreen
import com.pasoatrazo.ui.screens.GalleryScreen
import com.pasoatrazo.ui.screens.HomeScreen
import com.pasoatrazo.ui.screens.LessonPlayerScreen
import com.pasoatrazo.ui.screens.LessonsScreen
import com.pasoatrazo.ui.screens.OnboardingScreen
import com.pasoatrazo.ui.theme.PasoATrazoTheme
import com.pasoatrazo.ui.vm.CatalogueUiState
import com.pasoatrazo.ui.vm.GalleryUiState
import com.pasoatrazo.ui.vm.HomeUiState
import com.pasoatrazo.ui.vm.LessonPlayerUiState
import com.pasoatrazo.ui.vm.SaveState
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens to PNG files so the README and the download page can show the actual
 * UI without a device or an emulator. Run with:
 *
 *     ./gradlew :ui:testDebugUnitTest --tests "*ScreenshotTest*"
 *
 * Output: PNG files under build/screenshots (copied to docs/img by the release checklist).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-rES-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        val directory = File("build/screenshots").apply { mkdirs() }
        compose.waitForIdle()
        // Draw the decor view straight onto a software bitmap: captureToImage() relies on a
        // PixelCopy redraw that Robolectric cannot force outside an emulator.
        val view = compose.activity.window.decorView
        val width = if (view.width > 0) view.width else 1080
        val height = if (view.height > 0) view.height else 2340
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        FileOutputStream(File(directory, "$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun sampleLesson() = Lesson(
        id = "gato-simple",
        title = LocalizedText("Gato", "Cat"),
        description = LocalizedText("Cabeza, orejas y hocico.", "Head, ears and muzzle."),
        level = LessonLevel.INTERMEDIATE,
        estimatedMinutes = 7,
        steps = listOf(
            LessonStep(
                index = 0,
                title = LocalizedText("Cabeza", "Head"),
                guides = listOf(
                    com.pasoatrazo.domain.model.GuidePath(
                        points = (0..24).map {
                            val angle = Math.toRadians(it * 15.0)
                            com.pasoatrazo.domain.model.GuidePoint(
                                x = (0.5 + 0.18 * Math.cos(angle)).toFloat(),
                                y = (0.45 + 0.18 * Math.sin(angle)).toFloat(),
                            )
                        },
                        closed = true,
                    ),
                ),
            ),
            LessonStep(index = 1, title = LocalizedText("Orejas", "Ears")),
            LessonStep(index = 2, title = LocalizedText("Ojos", "Eyes")),
        ),
    )

    @Test
    fun captureAll() {
        compose.setContent {
            PasoATrazoTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreen(
                        state = HomeUiState(
                            loading = false,
                            lessons = listOf(
                                sampleLesson(),
                                sampleLesson().copy(id = "manzana", title = LocalizedText("Manzana", "Apple"), level = LessonLevel.BEGINNER, estimatedMinutes = 4),
                                sampleLesson().copy(id = "ojo", title = LocalizedText("Ojo detallado", "Detailed eye"), level = LessonLevel.ADVANCED, estimatedMinutes = 13),
                            ),
                            progress = mapOf("gato-simple" to LessonProgress("gato-simple", 1, false, 0L)),
                            streakDays = 4,
                            lastDrawing = DrawingSummary(1L, "Mi gato", 0L, null, 12),
                            completedLessons = 3,
                            totalLessons = 21,
                        ),
                        languageTag = "es",
                        onOpenLesson = {},
                        onOpenAllLessons = {},
                        onFreeCanvas = {},
                        onOpenDrawing = {},
                        onOpenGallery = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        capture("01-home")
    }

    @Test
    fun captureLessons() {
        compose.setContent {
            PasoATrazoTheme {
                LessonsScreen(
                    state = CatalogueUiState(loading = false, lessons = listOf(sampleLesson())),
                    languageTag = "es",
                    onOpenLesson = {},
                    onBack = {},
                )
            }
        }
        capture("02-lessons")
    }

    @Test
    fun captureLessonPlayer() {
        compose.setContent {
            PasoATrazoTheme {
                LessonPlayerScreen(
                    session = DrawingSession(Drawing.empty()),
                    state = LessonPlayerUiState(loading = false, lesson = sampleLesson(), stepIndex = 0),
                    languageTag = "es",
                    onBack = {},
                    onNext = {},
                    onPrevious = {},
                    onRepeat = {},
                    onToggleResult = {},
                    onFinishedDismissed = {},
                )
            }
        }
        capture("03-lesson-player")
    }

    @Test
    fun captureEditor() {
        compose.setContent {
            PasoATrazoTheme {
                EditorScreen(
                    session = DrawingSession(Drawing.empty(title = "Mi gato")),
                    saveState = SaveState.Saved,
                    pendingExport = null,
                    toolsOnLeft = false,
                    onBack = {},
                    onRename = {},
                    onSaveNow = {},
                    onSaveAndExit = {},
                    onExport = { _: ExportFormat -> },
                    onShare = {},
                    onCompletePendingExport = {},
                )
            }
        }
        capture("04-editor")
    }

    @Test
    fun captureGallery() {
        compose.setContent {
            PasoATrazoTheme {
                GalleryScreen(
                    state = GalleryUiState(
                        loading = false,
                        drawings = listOf(
                            DrawingSummary(1L, "Mi gato", 0L, null, 24),
                            DrawingSummary(2L, "Manzana", 0L, null, 8),
                        ),
                    ),
                    pendingExport = null,
                    copyNameFormat = { it },
                    onOpen = {},
                    onNew = {},
                    onBack = {},
                    onDelete = {},
                    onDuplicate = { _, _ -> },
                    onExport = { _, _ -> },
                    onShare = {},
                    onCompletePendingExport = {},
                )
            }
        }
        capture("05-gallery")
    }

    @Test
    fun captureOnboarding() {
        compose.setContent {
            PasoATrazoTheme { OnboardingScreen(onFinish = {}) }
        }
        capture("06-onboarding")
    }
}
