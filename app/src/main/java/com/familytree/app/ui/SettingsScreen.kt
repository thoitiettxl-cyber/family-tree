package com.familytree.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.familytree.app.R
import com.familytree.app.data.AppSettings
import com.familytree.app.data.FamilyJson
import com.familytree.app.data.ImportResult
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.ui.theme.HeirloomCard
import com.familytree.app.ui.theme.HeirloomIconBadge
import com.familytree.app.ui.theme.HeirloomScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface ImportError {
    data class Unsupported(val version: Int?) : ImportError
    data class Invalid(val message: String?) : ImportError
    data object ReadFailed : ImportError
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    graph: FamilyGraph,
    perspectiveId: String?,
    focusId: String?,
    upDepth: Int,
    downDepth: Int,
    scrollState: ScrollState,
    bottomReserved: Dp,
    onSetEditorUnlocked: (Boolean) -> Unit,
    onSetSimpleNavBar: (Boolean) -> Unit,
    onEnableReminders: () -> Unit,
    onDisableReminders: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    onReplaceAll: suspend (FamilyGraph) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val contentResolver = context.contentResolver

    var showUnlockConfirm by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<FamilyGraph?>(null) }
    var importError by remember { mutableStateOf<ImportError?>(null) }

    val exportedJsonMessage = stringResource(R.string.scr_export_json_success)
    val exportedPdfMessage = stringResource(R.string.scr_export_pdf_success)
    val exportFailedMessage = stringResource(R.string.scr_export_failed)
    val importedMessage = stringResource(R.string.scr_import_success)
    val permissionDeniedMessage = stringResource(R.string.scr_permission_reminders_denied)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onEnableReminders()
        } else {
            onShowSnackbar(permissionDeniedMessage)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = FamilyJson.encode(graph)
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("no output stream")
                    }.isSuccess
                }
                onShowSnackbar(if (ok) exportedJsonMessage else exportFailedMessage)
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            PdfTreeExporter.writePdf(
                                context = context,
                                graph = graph,
                                perspectiveId = perspectiveId,
                                focusId = focusId,
                                upDepth = upDepth,
                                downDepth = downDepth,
                                out = out,
                            )
                            out.flush()
                        } ?: error("no output stream")
                    }.isSuccess
                }
                onShowSnackbar(if (ok) exportedPdfMessage else exportFailedMessage)
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                        if (text == null) ImportResult.Invalid(null) else FamilyJson.decode(text)
                    }.getOrElse { ImportResult.Invalid(null) }
                }
                when (result) {
                    is ImportResult.Success -> pendingImport = result.graph
                    is ImportResult.UnsupportedVersion ->
                        importError = ImportError.Unsupported(result.version)
                    is ImportResult.Invalid -> importError = ImportError.Invalid(result.message)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_list")
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HeirloomScreenHeader(
            eyebrow = stringResource(R.string.scr_settings_eyebrow),
            title = stringResource(R.string.scr_settings_title),
            modifier = Modifier.padding(top = 8.dp),
        )

        SettingsSection(
            title = stringResource(R.string.scr_settings_editing),
            icon = if (settings.editorUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (settings.editorUnlocked) {
                                R.string.scr_settings_mode_editor
                            } else {
                                R.string.scr_settings_mode_viewer
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (settings.editorUnlocked) {
                                R.string.scr_settings_mode_editor_subtitle
                            } else {
                                R.string.scr_settings_mode_viewer_subtitle
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                HeirloomIconBadge(
                    icon = if (settings.editorUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    containerColor = if (settings.editorUnlocked) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (settings.editorUnlocked) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            }
            if (settings.editorUnlocked) {
                OutlinedButton(
                    onClick = { onSetEditorUnlocked(false) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("button_lock_editing"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scr_lock_editing))
                }
            } else {
                Button(
                    onClick = { showUnlockConfirm = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("button_unlock_editing"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scr_unlock_editing))
                }
            }
        }

        SettingsSection(
            title = stringResource(R.string.scr_settings_navigation),
            icon = Icons.Filled.Settings,
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.scr_simple_nav),
                subtitle = stringResource(R.string.scr_simple_nav_subtitle),
                checked = settings.simpleNavBar,
                onCheckedChange = { checked -> onSetSimpleNavBar(checked) },
                switchTag = "switch_simple_nav",
            )
        }

        SettingsSection(
            title = stringResource(R.string.scr_settings_reminders),
            icon = Icons.Filled.Notifications,
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.scr_daily_reminders),
                subtitle = stringResource(R.string.scr_daily_reminders_subtitle),
                checked = settings.remindersEnabled,
                onCheckedChange = { checked ->
                    if (checked) {
                        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                            PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onEnableReminders()
                        } else {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        onDisableReminders()
                    }
                },
                switchTag = "switch_reminders",
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            SettingsSwitchRow(
                title = stringResource(R.string.scr_lunar_calendar),
                subtitle = stringResource(R.string.scr_lunar_calendar_subtitle),
                checked = false,
                onCheckedChange = null,
                switchTag = "switch_lunar_calendar",
                enabled = false,
            )
        }

        SettingsSection(
            title = stringResource(R.string.scr_settings_data),
            icon = Icons.Filled.Share,
        ) {
            Button(
                onClick = { exportJsonLauncher.launch("family-tree.json") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("button_export_json"),
            ) {
                Text(stringResource(R.string.scr_export_json))
            }
            OutlinedButton(
                onClick = { importJsonLauncher.launch(arrayOf("application/json")) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("button_import_json"),
            ) {
                Text(stringResource(R.string.scr_import_json))
            }
            OutlinedButton(
                onClick = { exportPdfLauncher.launch("family-tree.pdf") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("button_export_pdf"),
            ) {
                Text(stringResource(R.string.scr_export_pdf))
            }
        }

        HeirloomCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.scr_offline_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(bottomReserved + 16.dp))
    }

    if (showUnlockConfirm) {
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { showUnlockConfirm = false },
            title = { Text(stringResource(R.string.scr_unlock_dialog_title)) },
            text = { Text(stringResource(R.string.scr_unlock_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showUnlockConfirm = false
                        onSetEditorUnlocked(true)
                    },
                    modifier = Modifier.testTag("confirm_unlock_button"),
                ) {
                    Text(stringResource(R.string.scr_unlock_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockConfirm = false }) {
                    Text(stringResource(R.string.scr_cancel))
                }
            },
        )
    }

    pendingImport?.let { importedGraph ->
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.scr_import_dialog_title)) },
            text = { Text(stringResource(R.string.scr_import_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingImport = null
                        scope.launch {
                            val ok = runCatching { onReplaceAll(importedGraph) }.isSuccess
                            if (ok) {
                                onShowSnackbar(importedMessage)
                            } else {
                                importError = ImportError.ReadFailed
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_import_button"),
                ) {
                    Text(stringResource(R.string.scr_import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text(stringResource(R.string.scr_cancel))
                }
            },
        )
    }

    importError?.let { error ->
        val message = when (error) {
            is ImportError.Unsupported -> {
                val versionText = error.version?.toString()
                    ?: stringResource(R.string.scr_import_unknown_version)
                stringResource(R.string.scr_import_unsupported_version, versionText)
            }

            is ImportError.Invalid -> stringResource(R.string.scr_import_invalid_generic)

            ImportError.ReadFailed -> stringResource(R.string.scr_import_read_failed)
        }
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { importError = null },
            title = { Text(stringResource(R.string.scr_import_failed_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { importError = null }) {
                    Text(stringResource(R.string.scr_ok))
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeirloomIconBadge(
                icon = icon,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                size = 30.dp,
                iconSize = 16.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        HeirloomCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    switchTag: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.7f),
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            ),
            modifier = Modifier.testTag(switchTag),
        )
    }
}
