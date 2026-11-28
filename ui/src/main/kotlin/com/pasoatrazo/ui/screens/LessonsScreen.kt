package com.pasoatrazo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.components.EmptyState
import com.pasoatrazo.ui.components.PasoTopBar
import com.pasoatrazo.ui.vm.CatalogueUiState
import androidx.compose.material3.Scaffold

@Composable
fun LessonsScreen(
    state: CatalogueUiState,
    languageTag: String,
    onOpenLesson: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedLevel by remember { mutableStateOf<LessonLevel?>(null) }
    val filtered: List<Lesson> = remember(state.lessons, selectedLevel) {
        if (selectedLevel == null) state.lessons else state.lessons.filter { it.level == selectedLevel }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PasoTopBar(
                title = stringResource(R.string.lessons_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            Text(
                text = stringResource(R.string.lessons_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = { selectedLevel = null },
                    label = { Text(stringResource(R.string.level_all)) },
                )
                LessonLevel.entries.forEach { level ->
                    FilterChip(
                        selected = selectedLevel == level,
                        onClick = { selectedLevel = level },
                        label = { Text(levelLabel(level)) },
                    )
                }
            }

            if (filtered.isEmpty() && !state.loading) {
                EmptyState(
                    iconRes = R.drawable.ic_lessons,
                    title = stringResource(R.string.lessons_empty),
                    body = stringResource(R.string.lessons_subtitle),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { lesson ->
                        LessonCard(
                            lesson = lesson,
                            languageTag = languageTag,
                            progress = state.progress[lesson.id],
                            onClick = { onOpenLesson(lesson.id) },
                        )
                    }
                    if (state.loadIssues.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.lessons_load_error),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    lesson: Lesson,
    languageTag: String,
    progress: LessonProgress?,
    onClick: () -> Unit,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    text = lesson.title.forLanguage(languageTag),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                com.pasoatrazo.ui.components.LevelBadge(level = lesson.level)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = lesson.description.forLanguage(languageTag),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.lessons_steps, lesson.stepCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.lessons_minutes, lesson.estimatedMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (progress?.completed == true) {
                    Text(
                        text = stringResource(R.string.lessons_completed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if ((progress?.completedSteps ?: 0) > 0) {
                    Text(
                        text = stringResource(R.string.lessons_in_progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}
