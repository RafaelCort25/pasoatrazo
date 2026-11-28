package com.pasoatrazo.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.repo.DrawingSummary
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.components.EmptyState
import com.pasoatrazo.ui.components.PasoTopBar
import com.pasoatrazo.ui.components.rememberCreateDocumentLauncher
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.export.PendingDocument
import com.pasoatrazo.ui.vm.GalleryUiState

@Composable
fun GalleryScreen(
    state: GalleryUiState,
    pendingExport: PendingDocument?,
    copyNameFormat: (String) -> String,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit,
    onDuplicate: (Long, String) -> Unit,
    onExport: (Long, ExportFormat) -> Unit,
    onShare: (Long) -> Unit,
    onCompletePendingExport: (String?) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<DrawingSummary?>(null) }
    val safLauncher = rememberCreateDocumentLauncher { uri -> onCompletePendingExport(uri) }

    LaunchedEffect(pendingExport) {
        if (pendingExport != null) safLauncher(pendingExport.fileName, pendingExport.mimeType)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PasoTopBar(title = stringResource(R.string.gallery_title), onBack = onBack)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                },
                text = { Text(stringResource(R.string.gallery_new)) },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.loading -> Unit
                state.drawings.isEmpty() -> EmptyState(
                    iconRes = R.drawable.ic_gallery,
                    title = stringResource(R.string.gallery_empty_title),
                    body = stringResource(R.string.gallery_empty_body),
                    actionLabel = stringResource(R.string.gallery_new),
                    onAction = onNew,
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.drawings, key = { it.id }) { summary ->
                        DrawingCard(
                            summary = summary,
                            onClick = { onOpen(summary.id) },
                            onDelete = { pendingDelete = summary },
                            onDuplicate = { onDuplicate(summary.id, copyNameFormat(summary.title)) },
                            onExport = { format -> onExport(summary.id, format) },
                            onShare = { onShare(summary.id) },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.gallery_delete_title)) },
            text = { Text(stringResource(R.string.gallery_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        pendingDelete = null
                    },
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun DrawingCard(
    summary: DrawingSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onShare: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                val path = summary.thumbnailPath
                val bitmap = remember(path) {
                    path?.let { BitmapFactory.decodeFile(it) }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = summary.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_gallery),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.title.ifBlank { stringResource(R.string.editor_untitled) },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.gallery_strokes, summary.strokeCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vertical),
                            contentDescription = stringResource(R.string.tool_more),
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_export_png)) },
                            onClick = { menuOpen = false; onExport(ExportFormat.PNG) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_export_jpg)) },
                            onClick = { menuOpen = false; onExport(ExportFormat.JPG) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_export_project)) },
                            onClick = { menuOpen = false; onExport(ExportFormat.PROJECT) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_share)) },
                            onClick = { menuOpen = false; onShare() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_duplicate)) },
                            onClick = { menuOpen = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.common_delete)) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(0.dp))
}
