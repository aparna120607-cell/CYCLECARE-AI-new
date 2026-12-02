package com.example.presentation.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.ReminderEntity
import com.example.domain.model.CycleRegularity
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PredictionMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.ThemeMode
import com.example.notifications.NotificationHelper
import com.example.presentation.CycleCareUiState
import com.example.ui.components.CycleCareCard
import com.example.ui.components.CycleCareTimePickerDialog
import com.example.ui.components.HealthDisclaimerDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.utils.DateUtils
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: CycleCareUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFirstDayOfWeekChange: (FirstDayOfWeekOption) -> Unit,
    onSaveCycleSettings: (CycleSettingsEntity) -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onAddCustomReminder: (String, String) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onSetAllRemindersEnabled: (Boolean) -> Unit,
    onDiscreetNotificationsChange: (Boolean) -> Unit,
    onReopenOnboarding: () -> Unit,
    onExportJson: suspend () -> String,
    onExportCsv: suspend () -> String,
    onImportJson: (String) -> Unit,
    onDeleteAllRecords: () -> Unit,
    onResetApplication: () -> Unit,
    onNotifyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        onNotifyFeedback(
            if (granted) "Notification permission granted."
            else "Notification permission denied. Enable in system settings anytime."
        )
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val payload = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                    onNotifyFeedback("JSON backup saved.")
                }.onFailure {
                    onNotifyFeedback("Could not write JSON file.")
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val payload = onExportCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                    onNotifyFeedback("CSV export saved.")
                }.onFailure {
                    onNotifyFeedback("Could not write CSV file.")
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val content = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: ""
                    onImportJson(content)
                }.onFailure {
                    onNotifyFeedback("Failed to read backup file.")
                }
            }
        }
    }

    var editingReminderTimeTarget by remember { mutableStateOf<ReminderEntity?>(null) }
    var showAddCustomReminderDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showResetAppDialog by remember { mutableStateOf(false) }

    var draftCycleLength by remember(uiState.settings.averageCycleLength) {
        mutableIntStateOf(uiState.settings.averageCycleLength)
    }
    var draftPeriodDuration by remember(uiState.settings.averagePeriodDuration) {
        mutableIntStateOf(uiState.settings.averagePeriodDuration)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Settings & Privacy",
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            // Appearance & Calendar Preferences
            item {
                CycleCareCard {
                    Text("Appearance & Calendar", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.launchPreferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("First Day of Week", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FirstDayOfWeekOption.entries.forEach { option ->
                            FilterChip(
                                selected = uiState.userPreferences.firstDayOfWeek == option,
                                onClick = { onFirstDayOfWeekChange(option) },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            // Cycle & Prediction Settings
            item {
                CycleCareCard {
                    Text("Cycle & Prediction Settings", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Baseline cycle length", style = MaterialTheme.typography.titleSmall)
                        Text("$draftCycleLength days", style = MaterialTheme.typography.titleSmall)
                    }
                    Slider(
                        value = draftCycleLength.toFloat(),
                        onValueChange = { draftCycleLength = it.roundToInt() },
                        onValueChangeFinished = {
                            onSaveCycleSettings(
                                uiState.settings.copy(averageCycleLength = draftCycleLength)
                            )
                        },
                        valueRange = 20f..45f,
                        steps = 24
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Baseline period duration", style = MaterialTheme.typography.titleSmall)
                        Text("$draftPeriodDuration days", style = MaterialTheme.typography.titleSmall)
                    }
                    Slider(
                        value = draftPeriodDuration.toFloat(),
                        onValueChange = { draftPeriodDuration = it.roundToInt() },
                        onValueChangeFinished = {
                            onSaveCycleSettings(
                                uiState.settings.copy(averagePeriodDuration = draftPeriodDuration)
                            )
                        },
                        valueRange = 2f..10f,
                        steps = 7
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Cycle Regularity", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CycleRegularity.entries.forEach { reg ->
                            FilterChip(
                                selected = uiState.settings.cycleRegularity == reg,
                                onClick = {
                                    onSaveCycleSettings(uiState.settings.copy(cycleRegularity = reg))
                                },
                                label = { Text(reg.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Prediction Method", style = MaterialTheme.typography.titleSmall)
                    PredictionMethod.entries.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveCycleSettings(uiState.settings.copy(predictionMethod = method))
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.settings.predictionMethod == method,
                                onClick = {
                                    onSaveCycleSettings(uiState.settings.copy(predictionMethod = method))
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(method.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    method.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Edit Onboarding Information")
                    }
                }
            }

            // Notifications & Reminders
            item {
                CycleCareCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Notifications & Reminders", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Allow notification permission for local reminders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                ) {
                                    Text("Allow")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Reminders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Master switch for all local notifications",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.reminderEnabled,
                            onCheckedChange = onSetAllRemindersEnabled
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Discreet Lock-Screen Previews", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Hide cycle details in notification text",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.launchPreferences.discreetNotifications,
                            onCheckedChange = onDiscreetNotificationsChange
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    uiState.reminders.forEach { reminder ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (reminder.reminderType == ReminderType.CUSTOM && reminder.customLabel.isNotBlank()) {
                                            reminder.customLabel
                                        } else {
                                            reminder.reminderType.label
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    TextButton(
                                        onClick = { editingReminderTimeTarget = reminder },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Time: ${DateUtils.formatTime24ToDisplay(reminder.reminderTime)}")
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (reminder.reminderType == ReminderType.CUSTOM) {
                                        IconButton(onClick = { onDeleteReminder(reminder.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete custom reminder"
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = reminder.enabled,
                                        onCheckedChange = { checked ->
                                            onSaveReminder(reminder.copy(enabled = checked))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showAddCustomReminderDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom Reminder")
                        }
                        TextButton(
                            onClick = { onSetAllRemindersEnabled(false) }
                        ) {
                            Text("Disable All")
                        }
                    }
                }
            }

            // Data Export, Import & Deletion
            item {
                CycleCareCard {
                    Text("Data Backup & Management", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Export your records in CSV or JSON format, or restore from a local JSON backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { createJsonLauncher.launch("cyclecare_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save JSON")
                        }
                        OutlinedButton(
                            onClick = { createCsvLauncher.launch("cyclecare_export.csv") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save CSV")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { openJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val csv = onExportCsv()
                                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val file = File(dir, "cyclecare_export.csv")
                                        file.writeText(csv)
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share CycleCare CSV")
                                        )
                                    }.onFailure {
                                        onNotifyFeedback("Unable to open share sheet.")
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share CSV")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showDeleteAllDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_all_records_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete All Personal Records")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetAppDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset Application")
                    }
                }
            }

            // Privacy, Security & Legal Information
            item {
                CycleCareCard(tonal = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy & Health Information", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Android Keystore AES-GCM local note encryption is active. All health records stay on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("privacy_policy_button")
                        ) {
                            Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Privacy Policy")
                        }
                        OutlinedButton(
                            onClick = { showDisclaimerDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("health_disclaimer_button")
                        ) {
                            Icon(Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Disclaimer")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "CycleCare Version ${BuildConfig.VERSION_NAME} (Offline-First Edition)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    editingReminderTimeTarget?.let { reminder ->
        CycleCareTimePickerDialog(
            initialTime24 = reminder.reminderTime,
            onTimeSelected = { newTime ->
                onSaveReminder(reminder.copy(reminderTime = newTime))
            },
            onDismiss = { editingReminderTimeTarget = null }
        )
    }

    if (showAddCustomReminderDialog) {
        var label by remember { mutableStateOf("") }
        var time by remember { mutableStateOf("18:00") }
        var pickTime by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddCustomReminderDialog = false },
            title = { Text("Add Custom Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Reminder label") },
                        singleLine = true
                    )
                    OutlinedButton(onClick = { pickTime = true }) {
                        Text("Time: ${DateUtils.formatTime24ToDisplay(time)}")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddCustomReminder(label, time)
                        showAddCustomReminderDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomReminderDialog = false }) {
                    Text("Cancel")
                }
            }
        )

        if (pickTime) {
            CycleCareTimePickerDialog(
                initialTime24 = time,
                onTimeSelected = { time = it },
                onDismiss = { pickTime = false }
            )
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDisclaimerDialog) {
        HealthDisclaimerDialog(onDismiss = { showDisclaimerDialog = false })
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete all health records?") },
            text = {
                Text("This permanently erases all logged periods, symptoms, daily wellness entries, and notes from this device. This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAllRecords()
                        showDeleteAllDialog = false
                    }
                ) {
                    Text("Delete Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResetAppDialog) {
        AlertDialog(
            onDismissRequest = { showResetAppDialog = false },
            title = { Text("Reset CycleCare?") },
            text = {
                Text("This deletes all health records, preferences, and reminders, and returns the app to onboarding.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetApplication()
                        showResetAppDialog = false
                    }
                ) {
                    Text("Reset App", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAppDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
