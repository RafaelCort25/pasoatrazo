package com.pasoatrazo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonLevel
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.components.LevelBadge
import com.pasoatrazo.ui.components.SectionHeader
import com.pasoatrazo.ui.vm.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    languageTag: String,
    onOpenLesson: (String) -> Unit,
    onOpenAllLessons: () -> Unit,
    onFreeCanvas: () -> Unit,
    onOpenDrawing: (Long) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            HomeHeader(
                state = state,
                onOpenGallery = onOpenGallery,
                onOpenSettings = onOpenSettings,
            )
        }
        item {
            ContinueCard(
                state = state,
                onFreeCanvas = onFreeCanvas,
                onOpenDrawing = onOpenDrawing,
            )
        }
        if (state.lessons.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.home_lessons_title),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    actionLabel = stringResource(R.string.home_see_all),
                    onAction = onOpenAllLessons,
                )
            }
            items(LessonLevel.entries) { level ->
                val lessons = state.lessons.filter { it.level == level }.take(3)
                if (lessons.isNotEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(
                            text = levelLabel(level),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        lessons.forEach { lesson ->
                            LessonRow(
                                lesson = lesson,
                                languageTag = languageTag,
                                progress = state.progress[lesson.id],
                                onClick = { onOpenLesson(lesson.id) },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, onOpenGallery: () -> Unit, onOpenSettings: () -> Unit) {
    Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenGallery) {
                Icon(
                    painter = painterResource(R.drawable.ic_gallery),
                    contentDescription = stringResource(R.string.home_gallery),
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.home_settings),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StreakPill(days = state.streakDays, modifier = Modifier.weight(1f))
            ProgressPill(
                completed = state.completedLessons,
                total = state.totalLessons,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StreakPill(days: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_flame),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (days > 0) {
                    stringResource(R.string.home_streak_days, days)
                } else {
                    stringResource(R.string.home_streak_none)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProgressPill(completed: Int, total: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(R.string.home_progress, completed, total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else completed.toFloat() / total },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun ContinueCard(
    state: HomeUiState,
    onFreeCanvas: () -> Unit,
    onOpenDrawing: (Long) -> Unit,
) {
    val last = state.lastDrawing
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (last != null) {
                    stringResource(R.string.home_last_drawing, last.title.ifBlank { stringResource(R.string.editor_untitled) })
                } else {
                    stringResource(R.string.home_free_canvas)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { if (last != null) onOpenDrawing(last.id) else onFreeCanvas() }) {
                    Text(
                        if (last != null) stringResource(R.string.home_continue) else stringResource(R.string.home_free_canvas),
                    )
                }
                OutlinedButton(onClick = onFreeCanvas) {
                    Text(stringResource(R.string.gallery_new))
                }
            }
        }
    }
}

@Composable
fun LessonRow(
    lesson: Lesson,
    languageTag: String,
    progress: LessonProgress?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (progress?.completed == true) R.drawable.ic_check else R.drawable.ic_lessons,
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.title.forLanguage(languageTag),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.lessons_steps, lesson.stepCount) +
                        " · " + stringResource(R.string.lessons_minutes, lesson.estimatedMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
            Spacer(Modifier.width(8.dp))
            if (progress?.completed == true) {
                LevelBadge(level = lesson.level)
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun levelLabel(level: LessonLevel): String = when (level) {
    LessonLevel.BEGINNER -> stringResource(R.string.level_beginner)
    LessonLevel.INTERMEDIATE -> stringResource(R.string.level_intermediate)
    LessonLevel.ADVANCED -> stringResource(R.string.level_advanced)
}
