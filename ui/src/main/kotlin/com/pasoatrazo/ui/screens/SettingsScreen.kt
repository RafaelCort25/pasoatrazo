package com.pasoatrazo.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pasoatrazo.domain.model.AppLanguage
import com.pasoatrazo.domain.model.Handedness
import com.pasoatrazo.domain.model.ThemeMode
import com.pasoatrazo.ui.R
import com.pasoatrazo.ui.components.ConfirmDialog
import com.pasoatrazo.ui.components.DividerLine
import com.pasoatrazo.ui.components.PasoTopBar
import com.pasoatrazo.ui.vm.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onHandedness: (Handedness) -> Unit,
    onShowGuides: (Boolean) -> Unit,
    onRotation: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onLicenses: () -> Unit,
) {
    val context = LocalContext.current
    var showReset by remember { mutableStateOf(false) }
    val settings = state.settings

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PasoTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            SectionLabel(stringResource(R.string.settings_appearance))
            SegmentedRow(
                options = ThemeMode.entries,
                selected = settings.theme,
                labelFor = {
                    when (it) {
                        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                    }
                },
                onSelect = onTheme,
            )
            Spacer(Modifier.height(12.dp))
            SegmentedRow(
                options = AppLanguage.entries,
                selected = settings.language,
                labelFor = {
                    when (it) {
                        AppLanguage.SPANISH -> stringResource(R.string.settings_language_es)
                        AppLanguage.ENGLISH -> stringResource(R.string.settings_language_en)
                    }
                },
                onSelect = onLanguage,
            )
            Spacer(Modifier.height(12.dp))
            SegmentedRow(
                options = Handedness.entries,
                selected = settings.handedness,
                labelFor = {
                    when (it) {
                        Handedness.RIGHT -> stringResource(R.string.settings_right)
                        Handedness.LEFT -> stringResource(R.string.settings_left)
                    }
                },
                onSelect = onHandedness,
            )

            Spacer(Modifier.height(20.dp))
            DividerLine()
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.settings_canvas))
            SwitchRow(
                label = stringResource(R.string.settings_guides),
                checked = settings.showGuides,
                onCheckedChange = onShowGuides,
            )
            SwitchRow(
                label = stringResource(R.string.settings_rotation),
                checked = settings.rotationEnabled,
                onCheckedChange = onRotation,
            )

            Spacer(Modifier.height(20.dp))
            DividerLine()
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.settings_about))
            LinkRow(stringResource(R.string.settings_about), onAbout)
            LinkRow(stringResource(R.string.settings_privacy), onPrivacy)
            LinkRow(stringResource(R.string.settings_licenses), onLicenses)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_version, state.versionName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(state.releasesUrl))
                        runCatching { context.startActivity(intent) }
                    },
                ) {
                    Text(stringResource(R.string.settings_check_updates))
                }
            }
            Text(
                text = stringResource(R.string.settings_check_updates_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))
            DividerLine()
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.settings_data))
            TextButton(onClick = { showReset = true }) {
                Text(
                    text = stringResource(R.string.settings_reset_progress),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showReset) {
        ConfirmDialog(
            title = stringResource(R.string.settings_reset_title),
            body = stringResource(R.string.settings_reset_body),
            confirmLabel = stringResource(R.string.common_delete),
            dismissLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                onResetProgress()
                showReset = false
            },
            onDismiss = { showReset = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun <T> SegmentedRow(
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(labelFor(option), maxLines = 1)
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutScreen(
    versionName: String,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PasoTopBar(title = stringResource(R.string.about_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.settings_version, versionName),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.about_intro), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
            InfoBlock(stringResource(R.string.about_no_data_title), stringResource(R.string.about_no_data_body))
            InfoBlock(stringResource(R.string.about_no_internet_title), stringResource(R.string.about_no_internet_body))
            InfoBlock(stringResource(R.string.about_license_title), stringResource(R.string.about_license_body))
            Spacer(Modifier.height(24.dp))
            Text(
                text = "© 2026 Paso a Trazo · CC BY 4.0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PasoTopBar(title = stringResource(R.string.privacy_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(stringResource(R.string.privacy_summary), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.privacy_body), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.privacy_permissions), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.privacy_none), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun LicensesScreen(licenses: List<LibraryLicense>, onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PasoTopBar(title = stringResource(R.string.settings_licenses), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.about_license_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DividerLine()
            licenses.forEach { license ->
                Column {
                    Text(license.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        license.license,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBlock(title: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

data class LibraryLicense(val name: String, val license: String)

/** Mirrors LICENSES.md; kept in code so the in-app screen needs no network or file parsing. */
val ThirdPartyLicenses: List<LibraryLicense> = listOf(
    LibraryLicense("Kotlin & Kotlin Coroutines", "Apache 2.0"),
    LibraryLicense("AndroidX (Compose, Lifecycle, Room, DataStore, Core)", "Apache 2.0"),
    LibraryLicense("kotlinx.serialization", "Apache 2.0"),
    LibraryLicense("JUnit 4", "Eclipse Public License 1.0"),
    LibraryLicense("Robolectric", "Apache 2.0"),
    LibraryLicense("Truth", "Apache 2.0"),
)
