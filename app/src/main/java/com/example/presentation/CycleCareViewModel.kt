package com.example.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.DailyWellnessEntity
import com.example.data.database.entity.PeriodEntity
import com.example.data.database.entity.ReminderEntity
import com.example.data.database.entity.SymptomEntity
import com.example.data.database.entity.UserPreferencesEntity
import com.example.data.preferences.AppLaunchPreferences
import com.example.data.preferences.CycleCarePreferencesDataStore
import com.example.data.repository.CycleCareRepository
import com.example.data.repository.OperationResult
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.CycleAnalysisResult
import com.example.domain.model.CycleRegularity
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FlowIntensity
import com.example.domain.model.PredictionMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import com.example.domain.model.ThemeMode
import com.example.domain.prediction.CyclePredictionEngine
import com.example.domain.usecase.CycleAnalyticsCalculator
import com.example.domain.usecase.InsightsReport
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class TrackSection(val label: String) {
    PERIODS("Periods"),
    SYMPTOMS("Symptoms")
}

data class CycleCareUiState(
    val isLoading: Boolean = true,
    val periods: List<PeriodEntity> = emptyList(),
    val symptoms: List<SymptomEntity> = emptyList(),
    val dailyWellness: List<DailyWellnessEntity> = emptyList(),
    val settings: CycleSettingsEntity = CycleSettingsEntity(),
    val reminders: List<ReminderEntity> = emptyList(),
    val userPreferences: UserPreferencesEntity = UserPreferencesEntity(),
    val launchPreferences: AppLaunchPreferences = AppLaunchPreferences(),
    val analysis: CycleAnalysisResult = CyclePredictionEngine.analyze(emptyList(), CycleSettingsEntity()),
    val insights: InsightsReport = CycleAnalyticsCalculator.buildInsightsReport(
        emptyList(), emptyList(), emptyList(),
        CyclePredictionEngine.analyze(emptyList(), CycleSettingsEntity())
    ),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val selectedTrackDate: LocalDate = LocalDate.now(),
    val activeTrackSection: TrackSection = TrackSection.PERIODS,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

private data class DatabaseBundle(
    val periods: List<PeriodEntity>,
    val symptoms: List<SymptomEntity>,
    val wellness: List<DailyWellnessEntity>,
    val settings: CycleSettingsEntity,
    val reminders: List<ReminderEntity>,
    val userPreferences: UserPreferencesEntity
)

private data class LocalUiSelections(
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val selectedTrackDate: LocalDate = LocalDate.now(),
    val activeTrackSection: TrackSection = TrackSection.PERIODS,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val initialized: Boolean = false
)

class CycleCareViewModel(
    private val appContext: Context,
    private val repository: CycleCareRepository,
    private val preferencesDataStore: CycleCarePreferencesDataStore
) : ViewModel() {

    private val localSelections = MutableStateFlow(LocalUiSelections())

    private val databaseBundleFlow = combine(
        repository.periodsFlow,
        repository.symptomsFlow,
        repository.dailyWellnessFlow,
        repository.settingsFlow,
        repository.remindersFlow,
        repository.userPreferencesFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        DatabaseBundle(
            periods = arr[0] as List<PeriodEntity>,
            symptoms = arr[1] as List<SymptomEntity>,
            wellness = arr[2] as List<DailyWellnessEntity>,
            settings = arr[3] as CycleSettingsEntity,
            reminders = arr[4] as List<ReminderEntity>,
            userPreferences = arr[5] as UserPreferencesEntity
        )
    }

    val uiState: StateFlow<CycleCareUiState> = combine(
        databaseBundleFlow,
        preferencesDataStore.preferencesFlow,
        localSelections
    ) { db, launchPrefs, local ->
        val today = LocalDate.now()
        val analysis = CyclePredictionEngine.analyze(
            periods = db.periods,
            settings = db.settings,
            today = today
        )
        val insights = CycleAnalyticsCalculator.buildInsightsReport(
            periods = db.periods,
            symptoms = db.symptoms,
            wellnessEntries = db.wellness,
            analysis = analysis
        )
        CycleCareUiState(
            isLoading = !local.initialized,
            periods = db.periods,
            symptoms = db.symptoms,
            dailyWellness = db.wellness,
            settings = db.settings,
            reminders = db.reminders,
            userPreferences = db.userPreferences,
            launchPreferences = launchPrefs,
            analysis = analysis,
            insights = insights,
            selectedCalendarDate = local.selectedCalendarDate,
            selectedTrackDate = local.selectedTrackDate,
            activeTrackSection = local.activeTrackSection,
            feedbackMessage = local.feedbackMessage,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CycleCareUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
            localSelections.value = localSelections.value.copy(initialized = true)
            rescheduleRemindersSafely()
        }
    }

    fun clearMessages() {
        localSelections.value = localSelections.value.copy(
            feedbackMessage = null,
            errorMessage = null
        )
    }

    fun showFeedback(message: String) {
        localSelections.value = localSelections.value.copy(
            feedbackMessage = message,
            errorMessage = null
        )
    }

    fun selectCalendarDate(date: LocalDate) {
        localSelections.value = localSelections.value.copy(selectedCalendarDate = date)
    }

    fun selectTrackDate(date: LocalDate) {
        localSelections.value = localSelections.value.copy(selectedTrackDate = date)
    }

    fun setTrackSection(section: TrackSection) {
        localSelections.value = localSelections.value.copy(activeTrackSection = section)
    }

    fun openTrackForDate(date: LocalDate, section: TrackSection) {
        localSelections.value = localSelections.value.copy(
            selectedTrackDate = date,
            activeTrackSection = section
        )
    }

    fun completeOnboarding(
        lastPeriodStart: LocalDate?,
        lastPeriodEnd: LocalDate?,
        cycleLength: Int,
        periodDuration: Int,
        regularity: CycleRegularity,
        enablePeriodReminder: Boolean,
        enableDailySymptomReminder: Boolean,
        enableConfirmationReminder: Boolean,
        discreetNotifications: Boolean
    ) {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
            repository.saveCycleSettings(
                CycleSettingsEntity(
                    id = 1,
                    averageCycleLength = cycleLength,
                    averagePeriodDuration = periodDuration,
                    cycleRegularity = regularity,
                    predictionMethod = PredictionMethod.MEDIAN_RECENT,
                    reminderEnabled = enablePeriodReminder ||
                        enableDailySymptomReminder ||
                        enableConfirmationReminder
                )
            )

            if (lastPeriodStart != null) {
                repository.addPeriod(
                    startDate = lastPeriodStart,
                    endDate = lastPeriodEnd,
                    flowIntensity = FlowIntensity.MEDIUM,
                    notes = ""
                )
            }

            val existingReminders = uiState.value.reminders
            updateOrInsertOnboardingReminder(
                existingReminders,
                ReminderType.UPCOMING_PERIOD,
                enablePeriodReminder
            )
            updateOrInsertOnboardingReminder(
                existingReminders,
                ReminderType.DAILY_SYMPTOM,
                enableDailySymptomReminder
            )
            updateOrInsertOnboardingReminder(
                existingReminders,
                ReminderType.PERIOD_CONFIRMATION,
                enableConfirmationReminder
            )

            preferencesDataStore.setDiscreetNotifications(discreetNotifications)
            repository.updatePrivacyConsent(true)
            preferencesDataStore.setOnboardingCompleted(completed = true, privacyConsent = true)
            rescheduleRemindersSafely()
        }
    }

    private suspend fun updateOrInsertOnboardingReminder(
        existing: List<ReminderEntity>,
        type: ReminderType,
        enabled: Boolean
    ) {
        val found = existing.firstOrNull { it.reminderType == type }
        if (found != null) {
            repository.saveReminder(found.copy(enabled = enabled))
        } else {
            repository.saveReminder(
                ReminderEntity(
                    reminderType = type,
                    reminderTime = type.defaultTime,
                    enabled = enabled
                )
            )
        }
    }

    fun addPeriod(
        startDate: LocalDate,
        endDate: LocalDate?,
        flowIntensity: FlowIntensity,
        notes: String
    ) {
        viewModelScope.launch {
            when (val res = repository.addPeriod(startDate, endDate, flowIntensity, notes)) {
                is OperationResult.Success -> {
                    localSelections.value = localSelections.value.copy(
                        feedbackMessage = "Period record saved.",
                        errorMessage = null
                    )
                    rescheduleRemindersSafely()
                }
                is OperationResult.Error -> {
                    localSelections.value = localSelections.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun updatePeriod(period: PeriodEntity) {
        viewModelScope.launch {
            when (val res = repository.updatePeriod(period)) {
                is OperationResult.Success -> {
                    localSelections.value = localSelections.value.copy(
                        feedbackMessage = "Period record updated.",
                        errorMessage = null
                    )
                    rescheduleRemindersSafely()
                }
                is OperationResult.Error -> {
                    localSelections.value = localSelections.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun deletePeriod(id: Long) {
        viewModelScope.launch {
            repository.deletePeriod(id)
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "Period record deleted.",
                errorMessage = null
            )
            rescheduleRemindersSafely()
        }
    }

    fun confirmPredictedPeriodStarted(startDate: LocalDate) {
        addPeriod(
            startDate = startDate,
            endDate = null,
            flowIntensity = FlowIntensity.MEDIUM,
            notes = ""
        )
    }

    fun dismissConfirmationPromptForToday() {
        viewModelScope.launch {
            preferencesDataStore.setDismissedConfirmDate(LocalDate.now().toString())
        }
    }

    fun toggleSymptom(
        date: LocalDate,
        type: SymptomType,
        intensity: SymptomIntensity,
        currentlyLogged: Boolean
    ) {
        viewModelScope.launch {
            if (currentlyLogged) {
                repository.deleteSymptom(date, type)
            } else {
                repository.upsertSymptom(date, type, intensity)
            }
        }
    }

    fun saveSymptom(
        date: LocalDate,
        type: SymptomType,
        intensity: SymptomIntensity,
        notes: String = ""
    ) {
        viewModelScope.launch {
            repository.upsertSymptom(date, type, intensity, notes)
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "${type.label} saved."
            )
        }
    }

    fun deleteSymptom(id: Long) {
        viewModelScope.launch {
            repository.deleteSymptom(id)
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "Symptom removed."
            )
        }
    }

    fun saveDailyWellness(
        date: LocalDate,
        sleepQuality: Int?,
        energyLevel: Int?,
        appetite: AppetiteLevel?,
        flowIntensity: FlowIntensity?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.upsertDailyWellness(
                date = date,
                sleepQuality = sleepQuality,
                energyLevel = energyLevel,
                appetite = appetite,
                flowIntensity = flowIntensity,
                notes = notes
            )
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "Daily check-in updated."
            )
        }
    }

    fun saveCycleSettings(settings: CycleSettingsEntity) {
        viewModelScope.launch {
            repository.saveCycleSettings(settings)
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "Cycle settings updated."
            )
            rescheduleRemindersSafely()
        }
    }

    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.saveReminder(reminder)
            if (reminder.enabled && !uiState.value.settings.reminderEnabled) {
                repository.saveCycleSettings(uiState.value.settings.copy(reminderEnabled = true))
            }
            rescheduleRemindersSafely()
        }
    }

    fun addCustomReminder(label: String, time: String) {
        viewModelScope.launch {
            repository.saveReminder(
                ReminderEntity(
                    reminderType = ReminderType.CUSTOM,
                    reminderTime = time,
                    enabled = true,
                    customLabel = label.trim().ifBlank { "Personal wellness reminder" }
                )
            )
            if (!uiState.value.settings.reminderEnabled) {
                repository.saveCycleSettings(uiState.value.settings.copy(reminderEnabled = true))
            }
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "Custom reminder added."
            )
            rescheduleRemindersSafely()
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            rescheduleRemindersSafely()
        }
    }

    fun setAllRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAllRemindersEnabled(enabled)
            localSelections.value = localSelections.value.copy(
                feedbackMessage = if (enabled) "Notifications enabled." else "All notifications paused."
            )
            rescheduleRemindersSafely()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
            preferencesDataStore.setThemeMode(mode)
        }
    }

    fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        viewModelScope.launch {
            repository.updateFirstDayOfWeek(option)
        }
    }

    fun setDiscreetNotifications(discreet: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setDiscreetNotifications(discreet)
        }
    }

    suspend fun exportJson(): String = repository.exportAsJson()

    suspend fun exportCsv(): String = repository.exportAsCsv()

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            when (val res = repository.importFromJson(rawJson)) {
                is OperationResult.Success -> {
                    localSelections.value = localSelections.value.copy(
                        feedbackMessage = "Imported ${res.data} record(s) from backup."
                    )
                    rescheduleRemindersSafely()
                }
                is OperationResult.Error -> {
                    localSelections.value = localSelections.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun deleteAllHealthRecords() {
        viewModelScope.launch {
            repository.deleteAllHealthRecords()
            localSelections.value = localSelections.value.copy(
                feedbackMessage = "All local health records permanently deleted."
            )
            rescheduleRemindersSafely()
        }
    }

    fun resetApplication() {
        viewModelScope.launch {
            repository.resetApplicationData()
            preferencesDataStore.resetAll()
            localSelections.value = LocalUiSelections(
                initialized = true,
                feedbackMessage = "Application reset complete."
            )
            rescheduleRemindersSafely()
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            preferencesDataStore.setOnboardingCompleted(
                completed = false,
                privacyConsent = uiState.value.launchPreferences.privacyConsentAccepted
            )
        }
    }

    private fun rescheduleRemindersSafely() {
        runCatching {
            val state = uiState.value
            ReminderScheduler.scheduleAll(appContext, state.settings, state.reminders)
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: CycleCareRepository,
        private val preferencesDataStore: CycleCarePreferencesDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CycleCareViewModel(appContext, repository, preferencesDataStore) as T
        }
    }
}
