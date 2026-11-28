package com.pasoatrazo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.model.GuidePath
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.canvas.DrawingCanvas
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.components.PasoTopBar
import com.pasoatrazo.ui.vm.LessonPlayerUiState

@Composable
fun LessonPlayerScreen(
    session: DrawingSession,
    state: LessonPlayerUiState,
    languageTag: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRepeat: () -> Unit,
    onToggleResult: () -> Unit,
    onFinishedDismissed: () -> Unit,
) {
    BackHandler { onBack() }

    // "Repeat step" clears the practice layer through a monotonically increasing signal.
    LaunchedEffect(state.clearSignal) {
        if (state.clearSignal > 0) session.clearActiveLayer()
    }

    val lesson = state.lesson
    val step = lesson?.stepAt(state.stepIndex)
    val guides: List<GuidePath> = when {
        lesson == null -> emptyList()
        state.showResult -> lesson.steps.flatMap { it.guides }
        else -> step?.guides ?: emptyList()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PasoTopBar(
                title = lesson?.title?.forLanguage(languageTag) ?: stringResource(R.string.lessons_title),
                onBack = onBack,
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (lesson != null) {
                                stringResource(R.string.lesson_step_of, state.stepIndex + 1, lesson.stepCount)
                            } else {
                                ""
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onToggleResult) {
                            Text(
                                stringResource(
                                    if (state.showResult) R.string.lesson_hide_result else R.string.lesson_show_result,
                                ),
                            )
                        }
                    }
                    if (step != null && !state.showResult) {
                        Text(
                            text = step.title.forLanguage(languageTag),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        step.hint?.let { hint ->
                            Text(
                                text = hint.forLanguage(languageTag),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (lesson != null) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (state.stepIndex + 1).toFloat() / lesson.stepCount },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onPrevious,
                            enabled = state.stepIndex > 0,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.lesson_previous)) }

                        OutlinedButton(
                            onClick = onRepeat,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.lesson_repeat)) }

                        Button(
                            onClick = onNext,
                            modifier = Modifier.weight(1f),
                            enabled = lesson != null,
                        ) {
                            Text(
                                text = if (lesson != null && state.stepIndex >= lesson.stepCount - 1) {
                                    stringResource(R.string.lesson_finish)
                                } else {
                                    stringResource(R.string.lesson_next)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (lesson == null) {
                Text(
                    text = stringResource(R.string.lesson_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.lesson_practice_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
                DrawingCanvas(
                    session = session,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                    canvasDescription = stringResource(R.string.a11y_canvas),
                    guides = guides,
                    guideColor = MaterialTheme.colorScheme.secondary,
                    enableRotation = session.rotationEnabled,
                )
            }
        }
    }

    if (state.finished) {
        AlertDialog(
            onDismissRequest = onFinishedDismissed,
            title = { Text(stringResource(R.string.lesson_completed_title)) },
            text = { Text(stringResource(R.string.lesson_completed_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onFinishedDismissed()
                        onBack()
                    },
                ) { Text(stringResource(R.string.common_done)) }
            },
        )
    }
}
