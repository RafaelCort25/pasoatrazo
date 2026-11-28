package com.pasoatrazo.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonStep
import com.pasoatrazo.domain.model.LocalizedText
import com.pasoatrazo.domain.repo.DrawingSummary
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.screens.EditorScreen
import com.pasoatrazo.ui.screens.GalleryScreen
import com.pasoatrazo.ui.screens.LessonPlayerScreen
import com.pasoatrazo.ui.screens.OnboardingScreen
import com.pasoatrazo.ui.theme.PasoATrazoTheme
import com.pasoatrazo.ui.vm.GalleryUiState
import com.pasoatrazo.ui.vm.LessonPlayerUiState
import com.pasoatrazo.ui.vm.SaveState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The three user journeys that would hurt most if they broke: first-run onboarding, opening the
 * lesson player, and the empty gallery. They run on the JVM through Robolectric, so CI needs no
 * emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-rES-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CriticalScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private fun sampleLesson() = Lesson(
        id = "gato-simple",
        title = LocalizedText(es = "Gato simple", en = "Simple cat"),
        description = LocalizedText(es = "Un gato en tres pasos", en = "A cat in three steps"),
        level = LessonLevel.BEGINNER,
        estimatedMinutes = 5,
        steps = listOf(
            LessonStep(index = 0, title = LocalizedText("Cabeza", "Head")),
            LessonStep(index = 1, title = LocalizedText("Orejas", "Ears")),
            LessonStep(index = 2, title = LocalizedText("Bigotes", "Whiskers")),
        ),
    )

    @Test
    fun onboardingShowsFirstStepAndSkip() {
        compose.setContent {
            PasoATrazoTheme { OnboardingScreen(onFinish = {}) }
        }

        compose.onNodeWithText("Aprende paso a paso").assertIsDisplayed()
        compose.onNodeWithText("Saltar").assertIsDisplayed()
        compose.onNodeWithText("Siguiente").assertIsDisplayed()
    }

    @Test
    fun onboardingAdvancesToTheLastPageAndStarts() {
        var finished = false
        compose.setContent {
            PasoATrazoTheme { OnboardingScreen(onFinish = { finished = true }) }
        }

        compose.onNodeWithText("Siguiente").performClick()
        compose.onNodeWithText("Siguiente").performClick()
        compose.onNodeWithText("Empezar a dibujar").performClick()

        org.junit.Assert.assertTrue(finished)
    }

    @Test
    fun lessonPlayerShowsStepCounterAndDisablesBackOnFirstStep() {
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

        compose.onNodeWithText("Paso 1 de 3").assertIsDisplayed()
        compose.onNodeWithText("Anterior").assertIsNotEnabled()
        compose.onNodeWithText("Siguiente").assertIsEnabled()
        compose.onNodeWithText("Cabeza").assertIsDisplayed()
    }

    @Test
    fun lessonPlayerOnLastStepOffersFinish() {
        compose.setContent {
            PasoATrazoTheme {
                LessonPlayerScreen(
                    session = DrawingSession(Drawing.empty()),
                    state = LessonPlayerUiState(loading = false, lesson = sampleLesson(), stepIndex = 2),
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

        compose.onNodeWithText("Paso 3 de 3").assertIsDisplayed()
        compose.onNodeWithText("Terminar lección").assertIsDisplayed()
        compose.onNodeWithText("Anterior").assertIsEnabled()
    }

    @Test
    fun emptyGalleryExplainsWhatToDo() {
        compose.setContent {
            PasoATrazoTheme {
                GalleryScreen(
                    state = GalleryUiState(loading = false, drawings = emptyList()),
                    pendingExport = null,
                    copyNameFormat = { "$it (copia)" },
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

        compose.onNodeWithText("Aquí vivirán tus dibujos").assertIsDisplayed()
        compose.onNodeWithText("Crea un lienzo o empieza una lección y tus dibujos aparecerán en esta galería.")
            .assertIsDisplayed()
    }

    @Test
    fun galleryShowsSavedDrawingTitles() {
        compose.setContent {
            PasoATrazoTheme {
                GalleryScreen(
                    state = GalleryUiState(
                        loading = false,
                        drawings = listOf(
                            DrawingSummary(
                                id = 1L,
                                title = "Mi gato",
                                updatedAt = 0L,
                                thumbnailPath = null,
                                strokeCount = 12,
                            ),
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

        compose.onNodeWithText("Mi gato").assertIsDisplayed()
        compose.onNodeWithText("12 trazos").assertIsDisplayed()
    }

    @Test
    fun editorShowsItsCoreTools() {
        compose.setContent {
            PasoATrazoTheme {
                EditorScreen(
                    session = DrawingSession(Drawing.empty()),
                    saveState = SaveState.Idle,
                    pendingExport = null,
                    toolsOnLeft = false,
                    onBack = {},
                    onRename = {},
                    onSaveNow = {},
                    onSaveAndExit = {},
                    onExport = {},
                    onShare = {},
                    onCompletePendingExport = {},
                )
            }
        }

        // Core tools must always be reachable from the editor chrome.
        compose.onNodeWithText("Lápiz").assertIsDisplayed()
        compose.onNodeWithText("Pluma").assertIsDisplayed()
        compose.onNodeWithText("Marcador").assertIsDisplayed()
        compose.onNodeWithText("Borrador").assertIsDisplayed()
        compose.onNodeWithContentDescription("Deshacer").assertExists()
        compose.onNodeWithContentDescription("Rehacer").assertExists()
    }
}
