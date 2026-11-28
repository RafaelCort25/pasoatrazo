package com.pasoatrazo.ui.components

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pasoatrazo.ui.R
import kotlin.math.roundToInt

/** Colours chosen for a warm, high-contrast palette that also works on the dark canvas. */
val DefaultPalette: List<Color> = listOf(
    Color(0xFF1D1D1F),
    Color(0xFF5B5B5F),
    Color(0xFFFFFFFF),
    Color(0xFFE4572E),
    Color(0xFFF2A541),
    Color(0xFFF2CC8F),
    Color(0xFF2A9D8F),
    Color(0xFF457B9D),
    Color(0xFF3D5A80),
    Color(0xFF6A4C93),
    Color(0xFFB5179E),
    Color(0xFFE56B6F),
    Color(0xFF8CB369),
    Color(0xFF386641),
    Color(0xFFBC6C25),
    Color(0xFF8D6E63),
)

fun Color.toArgbInt(): Int = toArgb()

@Composable
fun RenameDialog(
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.common_save)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(60) },
                singleLine = true,
                label = { Text(stringResource(R.string.editor_untitled)) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

/**
 * A small colour picker: a curated palette plus HSV sliders for anything else.
 *
 * Written in-house (no colour-picker dependency) so the whole UI stays original and the licence
 * list stays short.
 */
@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onPick: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var value by remember { mutableStateOf(initialHsv[2]) }

    val current = remember(hue, saturation, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tool_color)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DefaultPalette.chunked(8).forEach { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { swatch ->
                                ColorSwatch(
                                    color = swatch,
                                    selected = swatch.toArgb() == current.toArgb(),
                                    onSelect = { onPick(swatch) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(current)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                )
                LabeledSlider(
                    label = "H",
                    value = hue,
                    range = 0f..360f,
                    onChange = { hue = it },
                )
                LabeledSlider(
                    label = "S",
                    value = saturation,
                    range = 0f..1f,
                    onChange = { saturation = it },
                )
                LabeledSlider(
                    label = "V",
                    value = value,
                    range = 0f..1f,
                    onChange = { value = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(current) }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onSelect: () -> Unit) {
    val hex = remember(color) { String.format("#%06X", 0xFFFFFF and color.toArgb()) }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = CircleShape,
            )
            .clickable(onClick = onSelect)
            .semantics { contentDescription = hex },
    )
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Text(
            text = if (range.endInclusive > 2f) value.roundToInt().toString() else "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * SAF launcher used on API 24..28, where MediaStore inserts need a permission the app refuses to
 * request. The picker itself grants write access to exactly one file.
 */
@Composable
fun rememberCreateDocumentLauncher(onResult: (String?) -> Unit): (String, String) -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri -> onResult(uri?.toString()) }
    return { fileName, _ -> launcher.launch(fileName) }
}
