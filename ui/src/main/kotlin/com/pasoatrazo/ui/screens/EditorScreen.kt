package com.pasoatrazo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.model.BrushType
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Layer
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.canvas.DrawingCanvas
import com.pasoatrazo.ui.canvas.DrawingSession
import com.pasoatrazo.ui.components.ColorPickerDialog
import com.pasoatrazo.ui.components.ConfirmDialog
import com.pasoatrazo.ui.components.DividerLine
import com.pasoatrazo.ui.components.PasoTopBar
import com.pasoatrazo.ui.components.RenameDialog
import com.pasoatrazo.ui.components.rememberCreateDocumentLauncher
import com.pasoatrazo.ui.components.toArgbInt
import com.pasoatrazo.ui.components.ToolIconButton
import com.pasoatrazo.ui.export.ExportFormat
import com.pasoatrazo.ui.export.PendingDocument
import com.pasoatrazo.ui.vm.SaveState
import kotlin.math.roundToInt

/**
 * Free-drawing screen.
 *
 * The screen owns no drawing state: it reads and mutates the shared [DrawingSession], which keeps
 * the gesture path and the ViewModel autosave path independent of recomposition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    session: DrawingSession,
    saveState: SaveState,
    pendingExport: PendingDocument?,
    toolsOnLeft: Boolean,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onSaveNow: () -> Unit,
    onSaveAndExit: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onShare: () -> Unit,
    onCompletePendingExport: (String?) -> Unit,
) {
    var showLayers by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val requestExit = {
        if (session.isDirty) showExitDialog = true else onBack()
    }

    BackHandler { requestExit() }

    val safLauncher = rememberCreateDocumentLauncher { uri -> onCompletePendingExport(uri) }

    androidx.compose.runtime.LaunchedEffect(pendingExport) {
        if (pendingExport != null) {
            safLauncher(pendingExport.fileName, pendingExport.mimeType)
        }
    }

    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PasoTopBar(
                title = session.title.ifBlank { stringResource(R.string.editor_untitled) },
                onBack = requestExit,
                actions = {
                    TextButton(onClick = onSaveNow) {
                        Text(stringResource(R.string.common_save))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_vertical),
                                contentDescription = stringResource(R.string.tool_more),
                            )
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.editor_rename)) },
                                onClick = { showMenu = false; showRenameDialog = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.gallery_export_png)) },
                                onClick = { showMenu = false; onExport(ExportFormat.PNG) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.gallery_export_jpg)) },
                                onClick = { showMenu = false; onExport(ExportFormat.JPG) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.gallery_export_project)) },
                                onClick = { showMenu = false; onExport(ExportFormat.PROJECT) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.gallery_share)) },
                                onClick = { showMenu = false; onShare() },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            EditorBottomBar(
                session = session,
                onOpenColors = { showColors = true },
                onOpenLayers = { showLayers = true },
            )
        },
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (toolsOnLeft) {
                ToolRail(session = session, onOpenLayers = { showLayers = true }, onOpenColors = { showColors = true })
            }
            Box(modifier = Modifier.weight(1f)) {
                DrawingCanvas(
                    session = session,
                    modifier = Modifier.fillMaxSize(),
                    canvasDescription = stringResource(R.string.a11y_canvas),
                    enableRotation = session.rotationEnabled,
                )
                SaveStatusChip(saveState = saveState, modifier = Modifier.align(Alignment.TopCenter).padding(8.dp))
            }
            if (!toolsOnLeft) {
                ToolRail(session = session, onOpenLayers = { showLayers = true }, onOpenColors = { showColors = true })
            }
        }
    }

    if (showLayers) {
        LayersSheet(
            session = session,
            onDismiss = { showLayers = false },
        )
    }

    if (showColors) {
        ColorPickerDialog(
            initialColor = Color(session.brush.colorArgb),
            onPick = { picked ->
                session.applyBrush(session.brush.copy(colorArgb = picked.toArgbInt()))
                showColors = false
            },
            onDismiss = { showColors = false },
        )
    }

    if (showRenameDialog) {
        RenameDialog(
            initial = session.title,
            onConfirm = { newTitle ->
                onRename(newTitle)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false },
        )
    }

    if (showExitDialog) {
        ConfirmDialog(
            title = stringResource(R.string.editor_exit_title),
            body = stringResource(R.string.editor_exit_body),
            confirmLabel = stringResource(R.string.editor_exit_save),
            dismissLabel = stringResource(R.string.editor_exit_discard),
            onConfirm = {
                showExitDialog = false
                // The write completes before navigating, so leaving never loses the last strokes.
                onSaveAndExit()
            },
            onDismiss = {
                showExitDialog = false
                onBack()
            },
        )
    }
}

@Composable
private fun SaveStatusChip(saveState: SaveState, modifier: Modifier = Modifier) {
    val label = when (saveState) {
        SaveState.Saved -> stringResource(R.string.editor_saved)
        SaveState.Saving -> stringResource(R.string.editor_saving)
        SaveState.Failed -> stringResource(R.string.editor_save_failed)
        SaveState.Idle -> null
    } ?: return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        tonalElevation = 2.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToolRail(
    session: DrawingSession,
    onOpenLayers: () -> Unit,
    onOpenColors: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(64.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RailButton(
            iconRes = R.drawable.ic_undo,
            label = stringResource(R.string.tool_undo),
            enabled = session.undoAvailable,
            onClick = session::undo,
        )
        RailButton(
            iconRes = R.drawable.ic_redo,
            label = stringResource(R.string.tool_redo),
            enabled = session.redoAvailable,
            onClick = session::redo,
        )
        RailButton(
            iconRes = R.drawable.ic_layers,
            label = stringResource(R.string.tool_layers),
            onClick = onOpenLayers,
        )
        RailButton(
            iconRes = R.drawable.ic_zoom,
            label = stringResource(R.string.tool_reset_zoom),
            onClick = session::resetView,
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(session.brush.colorArgb))
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onOpenColors)
                .semantics { contentDescription = "color" },
        )
    }
}

@Composable
private fun RailButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            },
        )
    }
}

@Composable
private fun EditorBottomBar(
    session: DrawingSession,
    onOpenColors: () -> Unit,
    onOpenLayers: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrushButton(session, BrushType.PENCIL, R.drawable.ic_pencil, stringResource(R.string.tool_pencil))
                BrushButton(session, BrushType.PEN, R.drawable.ic_brush, stringResource(R.string.tool_pen))
                BrushButton(session, BrushType.MARKER, R.drawable.ic_marker, stringResource(R.string.tool_marker))
                BrushButton(session, BrushType.ERASER, R.drawable.ic_eraser, stringResource(R.string.tool_eraser))
                Spacer(Modifier.weight(1f))
                ToolIconButton(
                    iconRes = R.drawable.ic_palette,
                    label = stringResource(R.string.tool_color),
                    onClick = onOpenColors,
                    modifier = Modifier.width(64.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tool_size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = session.brush.widthPx,
                    onValueChange = { session.applyBrush(session.brush.copy(widthPx = it)) },
                    valueRange = 1f..48f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                Text(
                    text = session.brush.widthPx.roundToInt().toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.tool_opacity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = session.brush.opacity,
                    onValueChange = { session.applyBrush(session.brush.copy(opacity = it)) },
                    valueRange = 0.05f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                Text(
                    text = "${(session.brush.opacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BrushButton(
    session: DrawingSession,
    type: BrushType,
    iconRes: Int,
    label: String,
) {
    ToolIconButton(
        iconRes = iconRes,
        label = label,
        selected = session.brush.type == type,
        onClick = { session.chooseBrushType(type) },
        modifier = Modifier.width(64.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayersSheet(session: DrawingSession, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.layers_title), style = MaterialTheme.typography.titleLarge)
                ToolIconButton(
                    iconRes = R.drawable.ic_add,
                    label = stringResource(R.string.layer_add),
                    enabled = session.layerCount < Drawing.MAX_LAYERS,
                    onClick = { session.addLayer() },
                )
            }
            Spacer(Modifier.height(8.dp))
            DividerLine()
            Spacer(Modifier.height(8.dp))
            session.drawing.layers.asReversed().forEach { layer ->
                LayerRow(
                    layer = layer,
                    isActive = layer.id == session.activeLayerId,
                    canDelete = session.layerCount > Drawing.MIN_LAYERS,
                    onSelect = { session.selectLayer(layer.id) },
                    onToggleVisible = { session.updateLayerVisibility(layer.id, !layer.visible) },
                    onOpacity = { session.updateLayerOpacity(layer.id, it) },
                    onDelete = { session.removeLayer(layer.id) },
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { session.clearActiveLayer() }) {
                    Text(stringResource(R.string.tool_clear_layer))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_done)) }
            }
        }
    }
}

@Composable
private fun LayerRow(
    layer: Layer,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onToggleVisible: () -> Unit,
    onOpacity: (Float) -> Unit,
    onDelete: () -> Unit,
) {
    val name = layer.name.ifBlank {
        stringResource(R.string.layer_default_name, layer.id.toInt())
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    painter = painterResource(if (layer.visible) R.drawable.ic_eye else R.drawable.ic_eye_off),
                    contentDescription = stringResource(
                        if (layer.visible) R.string.layer_visible else R.string.layer_hidden,
                    ),
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${layer.strokes.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onDelete, enabled = canDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.layer_delete),
                    tint = if (canDelete) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.layer_opacity),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = layer.opacity,
                onValueChange = onOpacity,
                valueRange = 0f..1f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = "${(layer.opacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
