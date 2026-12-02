package com.example.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CycleRegularity
import com.example.ui.components.CycleCareCard
import com.example.ui.components.CycleCareDatePickerDialog
import com.example.ui.theme.LocalCycleSemanticColors
import com.example.utils.DateUtils
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    initialCycleLength: Int = 28,
    initialPeriodDuration: Int = 5,
    initialRegularity: CycleRegularity = CycleRegularity.NOT_SURE,
    onComplete: (
        lastPeriodStart: LocalDate?,
        lastPeriodEnd: LocalDate?,
        cycleLength: Int,
        periodDuration: Int,
        regularity: CycleRegularity,
        enablePeriodReminder: Boolean,
        enableSymptomReminder: Boolean,
        enableConfirmReminder: Boolean,
        discreetNotifications: Boolean
    ) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var lastPeriodStartIso by rememberSaveable { mutableStateOf<String?>(null) }
    var lastPeriodEndIso by rememberSaveable { mutableStateOf<String?>(null) }
    var cycleLength by rememberSaveable { mutableIntStateOf(initialCycleLength) }
    var periodDuration by rememberSaveable { mutableIntStateOf(initialPeriodDuration) }
    var regularity by rememberSaveable { mutableStateOf(initialRegularity) }

    var enablePeriodReminder by rememberSaveable { mutableStateOf(true) }
    var enableSymptomReminder by rememberSaveable { mutableStateOf(false) }
    var enableConfirmReminder by rememberSaveable { mutableStateOf(true) }
    var discreetNotifications by rememberSaveable { mutableStateOf(true) }

    var consentAccepted by rememberSaveable { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val lastPeriodStart = lastPeriodStartIso?.let { LocalDate.parse(it) }
    val lastPeriodEnd = lastPeriodEndIso?.let { LocalDate.parse(it) }

    val semantics = LocalCycleSemanticColors.current
    val gradientBg = Brush.verticalGradient(
        colors = listOf(semantics.gradientStart, MaterialTheme.colorScheme.background)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top bar with Back and Step Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step-- },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous onboarding step"
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Text(
                    text = "Step ${step + 1} of 5",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (step in 1..3) {
                    TextButton(
                        onClick = { step++ },
                        modifier = Modifier.testTag("onboarding_skip_step_button")
                    ) {
                        Text("Skip")
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step_transition"
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeStep()
                    1 -> FeaturesStep()
                    2 -> CycleInfoStep(
                        lastPeriodStart = lastPeriodStart,
                        lastPeriodEnd = lastPeriodEnd,
                        cycleLength = cycleLength,
                        periodDuration = periodDuration,
                        regularity = regularity,
                        onPickStartDate = { showStartPicker = true },
                        onPickEndDate = { showEndPicker = true },
                        onClearDates = {
                            lastPeriodStartIso = null
                            lastPeriodEndIso = null
                        },
                        onCycleLengthChange = { cycleLength = it },
                        onPeriodDurationChange = { periodDuration = it },
                        onRegularityChange = { regularity = it }
                    )
                    3 -> NotificationPreferencesStep(
                        enablePeriodReminder = enablePeriodReminder,
                        enableSymptomReminder = enableSymptomReminder,
                        enableConfirmReminder = enableConfirmReminder,
                        discreetNotifications = discreetNotifications,
                        onTogglePeriod = { enablePeriodReminder = it },
                        onToggleSymptom = { enableSymptomReminder = it },
                        onToggleConfirm = { enableConfirmReminder = it },
                        onToggleDiscreet = { discreetNotifications = it }
                    )
                    else -> PrivacyConsentStep(
                        consentAccepted = consentAccepted,
                        onConsentChanged = { consentAccepted = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (step < 4) {
                Button(
                    onClick = { step++ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_next_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = if (step == 0) "Get Started" else "Continue",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                }
            } else {
                Button(
                    onClick = {
                        onComplete(
                            lastPeriodStart,
                            lastPeriodEnd,
                            cycleLength,
                            periodDuration,
                            regularity,
                            enablePeriodReminder,
                            enableSymptomReminder,
                            enableConfirmReminder,
                            discreetNotifications
                        )
                    },
                    enabled = consentAccepted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_finish_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enter CycleCare",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showStartPicker) {
        CycleCareDatePickerDialog(
            initialDate = lastPeriodStart ?: LocalDate.now().minusDays(10),
            maxDate = LocalDate.now(),
            onDateSelected = { picked ->
                lastPeriodStartIso = picked.toString()
                if (lastPeriodEnd != null && lastPeriodEnd.isBefore(picked)) {
                    lastPeriodEndIso = null
                }
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        CycleCareDatePickerDialog(
            initialDate = lastPeriodEnd ?: lastPeriodStart ?: LocalDate.now(),
            maxDate = LocalDate.now(),
            onDateSelected = { picked ->
                if (lastPeriodStart == null || !picked.isBefore(lastPeriodStart)) {
                    lastPeriodEndIso = picked.toString()
                }
            },
            onDismiss = { showEndPicker = false }
        )
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_welcome),
            contentDescription = "CycleCare botanical moon phases illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(MaterialTheme.shapes.large)
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "Welcome to CycleCare",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "A calm, private space to log your periods, monitor daily physical and emotional patterns, and receive transparent cycle estimates — stored completely on your device.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FeaturesStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Designed for clarity & privacy",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Everything works offline with zero account sign-up required.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FeatureRowCard(
            icon = Icons.Default.CalendarMonth,
            title = "Period & Phase Calendar",
            description = "View actual bleeding logs, predicted upcoming cycles, and estimated ovulatory windows at a glance."
        )
        FeatureRowCard(
            icon = Icons.Default.Insights,
            title = "Transparent Cycle Statistics",
            description = "Calculated strictly from your recorded dates using median, mean, variability, and prediction intervals."
        )
        FeatureRowCard(
            icon = Icons.Default.Favorite,
            title = "Daily Symptom & Wellness Log",
            description = "Track cramps, mood shifts, sleep quality, energy levels, and personal notes in seconds."
        )
        FeatureRowCard(
            icon = Icons.Default.Lock,
            title = "Private by Design",
            description = "Encrypted local notes protected by Android Keystore, discreet reminders, and full CSV/JSON export or deletion."
        )
    }
}

@Composable
private fun FeatureRowCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    CycleCareCard(tonal = true) {
        Row(verticalAlignment = Alignment.Top) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CycleInfoStep(
    lastPeriodStart: LocalDate?,
    lastPeriodEnd: LocalDate?,
    cycleLength: Int,
    periodDuration: Int,
    regularity: CycleRegularity,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onClearDates: () -> Unit,
    onCycleLengthChange: (Int) -> Unit,
    onPeriodDurationChange: (Int) -> Unit,
    onRegularityChange: (CycleRegularity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Your cycle baseline",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "All fields are optional and can be updated anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CycleCareCard {
            Text("Last menstrual period", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onPickStartDate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_pick_start_date")
                ) {
                    Text(
                        text = lastPeriodStart?.let { "Start: ${DateUtils.formatShortMonthDay(it)}" }
                            ?: "Start date"
                    )
                }
                OutlinedButton(
                    onClick = onPickEndDate,
                    enabled = lastPeriodStart != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = lastPeriodEnd?.let { "End: ${DateUtils.formatShortMonthDay(it)}" }
                            ?: "End (optional)"
                    )
                }
            }
            if (lastPeriodStart != null) {
                TextButton(onClick = onClearDates) {
                    Text("Clear dates")
                }
            }
        }

        CycleCareCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Average cycle length", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$cycleLength days",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = cycleLength.toFloat(),
                onValueChange = { onCycleLengthChange(it.roundToInt()) },
                valueRange = 20f..45f,
                steps = 24
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Average period duration", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$periodDuration days",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = periodDuration.toFloat(),
                onValueChange = { onPeriodDurationChange(it.roundToInt()) },
                valueRange = 2f..10f,
                steps = 7
            )
        }

        CycleCareCard {
            Text("Cycle regularity", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            CycleRegularity.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onRegularityChange(option) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = regularity == option,
                        onClick = { onRegularityChange(option) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(option.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            option.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun NotificationPreferencesStep(
    enablePeriodReminder: Boolean,
    enableSymptomReminder: Boolean,
    enableConfirmReminder: Boolean,
    discreetNotifications: Boolean,
    onTogglePeriod: (Boolean) -> Unit,
    onToggleSymptom: (Boolean) -> Unit,
    onToggleConfirm: (Boolean) -> Unit,
    onToggleDiscreet: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "Gentle reminders",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Choose which local reminders you'd like. Sensitive details are hidden on your lock screen by default.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CycleCareCard {
            ReminderToggleRow(
                title = "Upcoming predicted period",
                subtitle = "Notify 1–2 days before an estimated period start",
                checked = enablePeriodReminder,
                onCheckedChange = onTogglePeriod
            )
            ReminderToggleRow(
                title = "Period start confirmation",
                subtitle = "Prompt you to confirm if a predicted period started",
                checked = enableConfirmReminder,
                onCheckedChange = onToggleConfirm
            )
            ReminderToggleRow(
                title = "Daily symptom check-in",
                subtitle = "Evening reminder to log symptoms and mood",
                checked = enableSymptomReminder,
                onCheckedChange = onToggleSymptom
            )
        }

        CycleCareCard(tonal = true) {
            ReminderToggleRow(
                title = "Discreet notification previews",
                subtitle = "Show generic wellness text instead of cycle details",
                checked = discreetNotifications,
                onCheckedChange = onToggleDiscreet
            )
        }
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PrivacyConsentStep(
    consentAccepted: Boolean,
    onConsentChanged: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "Privacy & Health Notice",
            style = MaterialTheme.typography.headlineLarge
        )

        CycleCareCard(tonal = true) {
            Text(
                text = stringResource(R.string.privacy_policy_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.privacy_policy_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        CycleCareCard {
            Text(
                text = stringResource(R.string.health_disclaimer_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.health_disclaimer_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onConsentChanged(!consentAccepted) }
                .testTag("onboarding_consent_row"),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = consentAccepted,
                    onCheckedChange = onConsentChanged,
                    modifier = Modifier.testTag("onboarding_consent_checkbox")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "I understand that CycleCare stores my data locally and provides informational cycle estimates, not medical advice or contraception.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
