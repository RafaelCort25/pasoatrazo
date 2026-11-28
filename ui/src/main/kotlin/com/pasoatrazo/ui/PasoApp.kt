package com.pasoatrazo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pasoatrazo.domain.model.AppSettings
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Handedness
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.screens.AboutScreen
import com.pasoatrazo.ui.screens.EditorScreen
import com.pasoatrazo.ui.screens.GalleryScreen
import com.pasoatrazo.ui.screens.HomeScreen
import com.pasoatrazo.ui.screens.LessonPlayerScreen
import com.pasoatrazo.ui.screens.LessonsScreen
import com.pasoatrazo.ui.screens.LicensesScreen
import com.pasoatrazo.ui.screens.OnboardingScreen
import com.pasoatrazo.ui.screens.PrivacyScreen
import com.pasoatrazo.ui.screens.SettingsScreen
import com.pasoatrazo.ui.screens.ThirdPartyLicenses
import com.pasoatrazo.ui.theme.PasoATrazoTheme
import com.pasoatrazo.ui.vm.CatalogueViewModel
import com.pasoatrazo.ui.vm.EditorEvent
import com.pasoatrazo.ui.vm.EditorViewModel
import com.pasoatrazo.ui.vm.GalleryEvent
import com.pasoatrazo.ui.vm.GalleryViewModel
import com.pasoatrazo.ui.vm.HomeViewModel
import com.pasoatrazo.ui.vm.LessonPlayerViewModel
import com.pasoatrazo.ui.vm.PlayerEvent
import com.pasoatrazo.ui.vm.SettingsViewModel
import kotlinx.coroutines.launch

/** Simple route model: a back stack of immutable screens, no navigation library needed. */
sealed interface Route {
    data object Onboarding : Route

    data object Home : Route

    data object Lessons : Route

    data class Lesson(val lessonId: String) : Route

    data object Gallery : Route

    data class Editor(val drawingId: Long) : Route

    data object Settings : Route

    data object About : Route

    data object Privacy : Route

    data object Licenses : Route
}

@Composable
fun PasoApp(deps: AppDependencies) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(deps) } },
    )
    val settingsState by settingsViewModel.state.collectAsStateWithLifecycle()
    val settings = settingsState.settings

    PasoATrazoTheme(themeMode = settings.theme) {
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val stack = remember {
            mutableStateListOf<Route>(
                if (settings.onboardingCompleted) Route.Home else Route.Onboarding,
            )
        }

        fun push(route: Route) {
            stack.add(route)
        }

        fun pop() {
            if (stack.size > 1) stack.removeAt(stack.lastIndex)
        }

        fun resetTo(route: Route) {
            stack.clear()
            stack.add(route)
        }

        val toolsOnLeft = settings.handedness == Handedness.LEFT

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (val route = stack.last()) {
                    Route.Onboarding -> OnboardingScreen(
                        onFinish = {
                            settingsViewModel.completeOnboarding()
                            resetTo(Route.Home)
                        },
                    )

                    Route.Home -> {
                        val homeViewModel: HomeViewModel = viewModel(
                            factory = viewModelFactory { initializer { HomeViewModel(deps) } },
                        )
                        val homeState by homeViewModel.state.collectAsStateWithLifecycle()
                        HomeScreen(
                            state = homeState,
                            languageTag = settings.language.tag,
                            onOpenLesson = { push(Route.Lesson(it)) },
                            onOpenAllLessons = { push(Route.Lessons) },
                            onFreeCanvas = { push(Route.Editor(0L)) },
                            onOpenDrawing = { push(Route.Editor(it)) },
                            onOpenGallery = { push(Route.Gallery) },
                            onOpenSettings = { push(Route.Settings) },
                        )
                    }

                    Route.Lessons -> {
                        val catalogueViewModel: CatalogueViewModel = viewModel(
                            factory = viewModelFactory { initializer { CatalogueViewModel(deps) } },
                        )
                        val catalogueState by catalogueViewModel.state.collectAsStateWithLifecycle()
                        LessonsScreen(
                            state = catalogueState,
                            languageTag = settings.language.tag,
                            onOpenLesson = { push(Route.Lesson(it)) },
                            onBack = { pop() },
                        )
                    }

                    is Route.Lesson -> {
                        val lessonViewModel: LessonPlayerViewModel = viewModel(
                            key = "lesson-${route.lessonId}",
                            factory = viewModelFactory { initializer { LessonPlayerViewModel(deps, route.lessonId) } },
                        )
                        val lessonState by lessonViewModel.state.collectAsStateWithLifecycle()
                        val practiceSession = remember(route.lessonId) {
                            DrawingSession(
                                Drawing.empty(
                                    title = "lesson-${route.lessonId}",
                                    now = System.currentTimeMillis(),
                                ),
                            ).apply {
                                configureGuides(settings.showGuides)
                                configureRotation(settings.rotationEnabled)
                            }
                        }
                        LaunchedEffect(Unit) {
                            lessonViewModel.playerEvents.collect { event ->
                                if (event is PlayerEvent.Finished) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = "🎉",
                                            withDismissAction = true,
                                        )
                                    }
                                }
                            }
                        }
                        LessonPlayerScreen(
                            session = practiceSession,
                            state = lessonState,
                            languageTag = settings.language.tag,
                            onBack = { pop() },
                            onNext = { lessonViewModel.next() },
                            onPrevious = { lessonViewModel.previous() },
                            onRepeat = { lessonViewModel.repeatStep() },
                            onToggleResult = { lessonViewModel.toggleResult() },
                            onFinishedDismissed = { lessonViewModel.dismissFinished() },
                        )
                    }

                    Route.Gallery -> {
                        val galleryViewModel: GalleryViewModel = viewModel(
                            factory = viewModelFactory { initializer { GalleryViewModel(deps) } },
                        )
                        val galleryState by galleryViewModel.state.collectAsStateWithLifecycle()
                        val pendingExport by galleryViewModel.pendingExport.collectAsStateWithLifecycle()
                        val context = LocalContext.current
                        val copyFormat = remember(context) {
                            { title: String ->
                                context.getString(R.string.gallery_copy_name, title.ifBlank {
                                    context.getString(R.string.editor_untitled)
                                })
                            }
                        }
                        LaunchedEffect(Unit) {
                            galleryViewModel.galleryEvents.collect { event ->
                                val message = when (event) {
                                    is GalleryEvent.Exported -> context.getString(R.string.gallery_exported)
                                    is GalleryEvent.Error -> event.message
                                }
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            }
                        }
                        GalleryScreen(
                            state = galleryState,
                            pendingExport = pendingExport,
                            copyNameFormat = copyFormat,
                            onOpen = { push(Route.Editor(it)) },
                            onNew = { push(Route.Editor(0L)) },
                            onBack = { pop() },
                            onDelete = { galleryViewModel.delete(it) },
                            onDuplicate = { id, title -> galleryViewModel.duplicate(id, title) },
                            onExport = { id, format -> galleryViewModel.export(id, format) },
                            onShare = { galleryViewModel.share(it, context.getString(R.string.gallery_share_chooser)) },
                            onCompletePendingExport = { galleryViewModel.completePendingExport(it) },
                        )
                    }

                    is Route.Editor -> {
                        val editorViewModel: EditorViewModel = viewModel(
                            key = "editor-${route.drawingId}",
                            factory = viewModelFactory {
                                initializer { EditorViewModel(deps, route.drawingId) }
                            },
                        )
                        val saveState by editorViewModel.saveState.collectAsStateWithLifecycle()
                        val pendingExport by editorViewModel.pendingExport.collectAsStateWithLifecycle()
                        val context = LocalContext.current
                        LaunchedEffect(Unit) {
                            editorViewModel.editorEvents.collect { event ->
                                val message = when (event) {
                                    is EditorEvent.Exported -> context.getString(R.string.gallery_exported)
                                    is EditorEvent.Shared -> null
                                    is EditorEvent.Error -> event.message
                                } ?: return@collect
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            }
                        }
                        EditorScreen(
                            session = editorViewModel.session,
                            saveState = saveState,
                            pendingExport = pendingExport,
                            toolsOnLeft = toolsOnLeft,
                            onBack = { pop() },
                            onRename = { editorViewModel.rename(it) },
                            onSaveNow = { editorViewModel.saveNow() },
                            onSaveAndExit = { editorViewModel.saveNow { pop() } },
                            onExport = { format -> editorViewModel.export(format) },
                            onShare = {
                                editorViewModel.share(
                                    ExportFormat.PNG,
                                    context.getString(R.string.gallery_share_chooser),
                                )
                            },
                            onCompletePendingExport = { editorViewModel.completePendingExport(it) },
                        )
                    }

                    Route.Settings -> SettingsScreen(
                        state = settingsState,
                        onBack = { pop() },
                        onTheme = settingsViewModel::setTheme,
                        onLanguage = settingsViewModel::setLanguage,
                        onHandedness = settingsViewModel::setHandedness,
                        onShowGuides = settingsViewModel::setShowGuides,
                        onRotation = settingsViewModel::setRotation,
                        onResetProgress = settingsViewModel::resetProgress,
                        onAbout = { push(Route.About) },
                        onPrivacy = { push(Route.Privacy) },
                        onLicenses = { push(Route.Licenses) },
                    )

                    Route.About -> AboutScreen(
                        versionName = settingsState.versionName,
                        onBack = { pop() },
                    )

                    Route.Privacy -> PrivacyScreen(onBack = { pop() })

                    Route.Licenses -> LicensesScreen(
                        licenses = ThirdPartyLicenses,
                        onBack = { pop() },
                    )
                }
            }
        }
    }
}

