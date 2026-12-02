package com.example.data.repository

import com.example.data.database.CycleCareDatabase
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.DailyWellnessEntity
import com.example.data.database.entity.PeriodEntity
import com.example.data.database.entity.ReminderEntity
import com.example.data.database.entity.SymptomEntity
import com.example.data.database.entity.UserPreferencesEntity
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.CycleRegularity
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FlowIntensity
import com.example.domain.model.PredictionMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import com.example.domain.model.ThemeMode
import com.example.security.KeystoreCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

sealed class OperationResult<out T> {
    data class Success<T>(val data: T) : OperationResult<T>()
    data class Error(val message: String) : OperationResult<Nothing>()
}

@Serializable
data class ExportPeriodDto(
    val startDate: String,
    val endDate: String? = null,
    val flowIntensity: String,
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class ExportSymptomDto(
    val date: String,
    val symptomType: String,
    val symptomIntensity: String,
    val notes: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class ExportWellnessDto(
    val date: String,
    val sleepQuality: Int? = null,
    val energyLevel: Int? = null,
    val appetite: String? = null,
    val flowIntensity: String? = null,
    val notes: String = ""
)

@Serializable
data class ExportSettingsDto(
    val averageCycleLength: Int = 28,
    val averagePeriodDuration: Int = 5,
    val cycleRegularity: String = CycleRegularity.NOT_SURE.name,
    val predictionMethod: String = PredictionMethod.MEDIAN_RECENT.name,
    val reminderEnabled: Boolean = true
)

@Serializable
data class CycleCareExportBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val settings: ExportSettingsDto,
    val periods: List<ExportPeriodDto>,
    val symptoms: List<ExportSymptomDto>,
    val dailyWellness: List<ExportWellnessDto>
)

class CycleCareRepository(
    private val database: CycleCareDatabase,
    private val cryptoManager: KeystoreCryptoManager = KeystoreCryptoManager()
) {
    private val periodDao = database.periodDao()
    private val symptomDao = database.symptomDao()
    private val wellnessDao = database.dailyWellnessDao()
    private val settingsDao = database.cycleSettingsDao()
    private val reminderDao = database.reminderDao()
    private val preferencesDao = database.userPreferencesDao()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val periodsFlow: Flow<List<PeriodEntity>> = periodDao.observeAllPeriodsDesc().map { list ->
        list.map { it.copy(notes = cryptoManager.decrypt(it.notes)) }
    }

    val symptomsFlow: Flow<List<SymptomEntity>> = symptomDao.observeAllSymptoms().map { list ->
        list.map { it.copy(notes = cryptoManager.decrypt(it.notes)) }
    }

    val dailyWellnessFlow: Flow<List<DailyWellnessEntity>> = wellnessDao.observeAllWellness().map { list ->
        list.map { it.copy(notes = cryptoManager.decrypt(it.notes)) }
    }

    val settingsFlow: Flow<CycleSettingsEntity> = settingsDao.observeSettings().map {
        it ?: CycleSettingsEntity()
    }

    val remindersFlow: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()

    val userPreferencesFlow: Flow<UserPreferencesEntity> = preferencesDao.observePreferences().map {
        it ?: UserPreferencesEntity()
    }

    suspend fun ensureDefaultsInitialized() {
        if (settingsDao.getSettings() == null) {
            settingsDao.upsertSettings(CycleSettingsEntity())
        }
        if (preferencesDao.getPreferences() == null) {
            preferencesDao.upsertPreferences(UserPreferencesEntity())
        }
        if (reminderDao.getAllReminders().isEmpty()) {
            reminderDao.insertReminder(
                ReminderEntity(
                    reminderType = ReminderType.UPCOMING_PERIOD,
                    reminderTime = ReminderType.UPCOMING_PERIOD.defaultTime,
                    enabled = false
                )
            )
            reminderDao.insertReminder(
                ReminderEntity(
                    reminderType = ReminderType.DAILY_SYMPTOM,
                    reminderTime = ReminderType.DAILY_SYMPTOM.defaultTime,
                    enabled = false
                )
            )
            reminderDao.insertReminder(
                ReminderEntity(
                    reminderType = ReminderType.PERIOD_CONFIRMATION,
                    reminderTime = ReminderType.PERIOD_CONFIRMATION.defaultTime,
                    enabled = false
                )
            )
        }
    }

    suspend fun addPeriod(
        startDate: LocalDate,
        endDate: LocalDate?,
        flowIntensity: FlowIntensity,
        notes: String,
        today: LocalDate = LocalDate.now()
    ): OperationResult<Long> {
        val validationError = validatePeriodDates(
            candidateId = null,
            startDate = startDate,
            endDate = endDate,
            today = today
        )
        if (validationError != null) return OperationResult.Error(validationError)

        val now = System.currentTimeMillis()
        val id = periodDao.insertPeriod(
            PeriodEntity(
                startDate = startDate,
                endDate = endDate,
                flowIntensity = flowIntensity,
                notes = cryptoManager.encrypt(notes.trim()),
                createdAt = now,
                updatedAt = now
            )
        )
        return OperationResult.Success(id)
    }

    suspend fun updatePeriod(
        period: PeriodEntity,
        today: LocalDate = LocalDate.now()
    ): OperationResult<Unit> {
        val validationError = validatePeriodDates(
            candidateId = period.id,
            startDate = period.startDate,
            endDate = period.endDate,
            today = today
        )
        if (validationError != null) return OperationResult.Error(validationError)

        val existing = periodDao.getPeriodById(period.id)
            ?: return OperationResult.Error("Period record no longer exists.")
        periodDao.updatePeriod(
            period.copy(
                notes = cryptoManager.encrypt(period.notes.trim()),
                createdAt = existing.createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
        return OperationResult.Success(Unit)
    }

    suspend fun deletePeriod(id: Long) {
        periodDao.deletePeriodById(id)
    }

    private suspend fun validatePeriodDates(
        candidateId: Long?,
        startDate: LocalDate,
        endDate: LocalDate?,
        today: LocalDate
    ): String? {
        if (startDate.isAfter(today)) {
            return "Actual period start date cannot be in the future."
        }
        if (endDate != null) {
            if (endDate.isBefore(startDate)) {
                return "End date cannot be earlier than the start date."
            }
            if (endDate.isAfter(today)) {
                return "Actual period end date cannot be in the future."
            }
            val durationDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
            if (durationDays > 30) {
                return "Period duration exceeds 30 days. Please double-check your selected dates."
            }
        }

        val allExisting = periodDao.getAllPeriodsAsc().filter { it.id != candidateId }
        val candidateEnd = endDate ?: startDate

        for (existing in allExisting) {
            if (existing.startDate == startDate) {
                return "A period record already starts on $startDate."
            }
            val existingEnd = existing.endDate ?: existing.startDate
            val overlaps = !candidateEnd.isBefore(existing.startDate) &&
                !startDate.isAfter(existingEnd)
            if (overlaps) {
                return "These dates overlap with an existing period (${existing.startDate} to $existingEnd)."
            }
        }
        return null
    }

    suspend fun upsertSymptom(
        date: LocalDate,
        symptomType: SymptomType,
        intensity: SymptomIntensity,
        notes: String = ""
    ): Long {
        val existing = symptomDao.getSymptomForDateAndType(date, symptomType)
        val encryptedNotes = cryptoManager.encrypt(notes.trim())
        return if (existing != null) {
            symptomDao.updateSymptom(
                existing.copy(
                    symptomIntensity = intensity,
                    notes = encryptedNotes
                )
            )
            existing.id
        } else {
            symptomDao.insertSymptom(
                SymptomEntity(
                    date = date,
                    symptomType = symptomType,
                    symptomIntensity = intensity,
                    notes = encryptedNotes,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteSymptom(id: Long) {
        symptomDao.deleteSymptomById(id)
    }

    suspend fun deleteSymptom(date: LocalDate, type: SymptomType) {
        symptomDao.deleteSymptomForDateAndType(date, type)
    }

    suspend fun upsertDailyWellness(
        date: LocalDate,
        sleepQuality: Int?,
        energyLevel: Int?,
        appetite: AppetiteLevel?,
        flowIntensity: FlowIntensity?,
        notes: String
    ) {
        val sanitizedSleep = sleepQuality?.coerceIn(1, 5)
        val sanitizedEnergy = energyLevel?.coerceIn(1, 5)
        val trimmedNotes = notes.trim()
        if (sanitizedSleep == null && sanitizedEnergy == null && appetite == null &&
            flowIntensity == null && trimmedNotes.isEmpty()
        ) {
            wellnessDao.deleteWellnessForDate(date)
            return
        }
        wellnessDao.upsertWellness(
            DailyWellnessEntity(
                date = date,
                sleepQuality = sanitizedSleep,
                energyLevel = sanitizedEnergy,
                appetite = appetite,
                flowIntensity = flowIntensity,
                notes = cryptoManager.encrypt(trimmedNotes),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveCycleSettings(settings: CycleSettingsEntity) {
        val clamped = settings.copy(
            id = 1,
            averageCycleLength = settings.averageCycleLength.coerceIn(15, 60),
            averagePeriodDuration = settings.averagePeriodDuration.coerceIn(1, 15)
        )
        settingsDao.upsertSettings(clamped)
    }

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        return if (reminder.id == 0L) {
            reminderDao.insertReminder(reminder)
        } else {
            reminderDao.updateReminder(reminder)
            reminder.id
        }
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.deleteReminderById(id)
    }

    suspend fun setAllRemindersEnabled(enabled: Boolean) {
        val currentSettings = settingsDao.getSettings() ?: CycleSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(reminderEnabled = enabled))
        val reminders = reminderDao.getAllReminders()
        reminders.forEach { reminder ->
            reminderDao.updateReminder(reminder.copy(enabled = enabled))
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        val current = preferencesDao.getPreferences() ?: UserPreferencesEntity()
        preferencesDao.upsertPreferences(current.copy(themeMode = mode))
    }

    suspend fun updateFirstDayOfWeek(option: FirstDayOfWeekOption) {
        val current = preferencesDao.getPreferences() ?: UserPreferencesEntity()
        preferencesDao.upsertPreferences(current.copy(firstDayOfWeek = option))
    }

    suspend fun updatePrivacyConsent(accepted: Boolean) {
        val current = preferencesDao.getPreferences() ?: UserPreferencesEntity()
        preferencesDao.upsertPreferences(
            current.copy(
                privacyPreferences = "localOnly=true,keystoreEncryptedNotes=true,consentAccepted=$accepted"
            )
        )
    }

    suspend fun exportAsJson(): String {
        val periods = periodDao.getAllPeriodsAsc().map {
            ExportPeriodDto(
                startDate = it.startDate.toString(),
                endDate = it.endDate?.toString(),
                flowIntensity = it.flowIntensity.name,
                notes = cryptoManager.decrypt(it.notes),
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val symptoms = symptomDao.getAllSymptoms().map {
            ExportSymptomDto(
                date = it.date.toString(),
                symptomType = it.symptomType.name,
                symptomIntensity = it.symptomIntensity.name,
                notes = cryptoManager.decrypt(it.notes),
                createdAt = it.createdAt
            )
        }
        val wellness = wellnessDao.getAllWellness().map {
            ExportWellnessDto(
                date = it.date.toString(),
                sleepQuality = it.sleepQuality,
                energyLevel = it.energyLevel,
                appetite = it.appetite?.name,
                flowIntensity = it.flowIntensity?.name,
                notes = cryptoManager.decrypt(it.notes)
            )
        }
        val settings = settingsDao.getSettings() ?: CycleSettingsEntity()
        val bundle = CycleCareExportBundle(
            exportedAtMillis = System.currentTimeMillis(),
            settings = ExportSettingsDto(
                averageCycleLength = settings.averageCycleLength,
                averagePeriodDuration = settings.averagePeriodDuration,
                cycleRegularity = settings.cycleRegularity.name,
                predictionMethod = settings.predictionMethod.name,
                reminderEnabled = settings.reminderEnabled
            ),
            periods = periods,
            symptoms = symptoms,
            dailyWellness = wellness
        )
        return json.encodeToString(bundle)
    }

    suspend fun exportAsCsv(): String {
        val sb = StringBuilder()
        sb.appendLine("record_type,date,end_date,category_or_type,intensity_or_value,extra,notes")
        val periods = periodDao.getAllPeriodsAsc()
        for (p in periods) {
            sb.appendLine(
                listOf(
                    "PERIOD",
                    p.startDate.toString(),
                    p.endDate?.toString() ?: "",
                    "MenstrualPeriod",
                    p.flowIntensity.name,
                    "",
                    csvEscape(cryptoManager.decrypt(p.notes))
                ).joinToString(",")
            )
        }
        val symptoms = symptomDao.getAllSymptoms()
        for (s in symptoms) {
            sb.appendLine(
                listOf(
                    "SYMPTOM",
                    s.date.toString(),
                    "",
                    s.symptomType.name,
                    s.symptomIntensity.name,
                    s.symptomType.category.name,
                    csvEscape(cryptoManager.decrypt(s.notes))
                ).joinToString(",")
            )
        }
        val wellness = wellnessDao.getAllWellness()
        for (w in wellness) {
            val extra = "sleep=${w.sleepQuality ?: ""};energy=${w.energyLevel ?: ""};appetite=${w.appetite?.name ?: ""}"
            sb.appendLine(
                listOf(
                    "DAILY_WELLNESS",
                    w.date.toString(),
                    "",
                    "DailyCheckIn",
                    w.flowIntensity?.name ?: "",
                    csvEscape(extra),
                    csvEscape(cryptoManager.decrypt(w.notes))
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun importFromJson(rawJson: String): OperationResult<Int> {
        return try {
            val bundle = json.decodeFromString<CycleCareExportBundle>(rawJson)
            var importedCount = 0

            val regularity = runCatching { CycleRegularity.valueOf(bundle.settings.cycleRegularity) }
                .getOrDefault(CycleRegularity.NOT_SURE)
            val method = runCatching { PredictionMethod.valueOf(bundle.settings.predictionMethod) }
                .getOrDefault(PredictionMethod.MEDIAN_RECENT)
            saveCycleSettings(
                CycleSettingsEntity(
                    id = 1,
                    averageCycleLength = bundle.settings.averageCycleLength,
                    averagePeriodDuration = bundle.settings.averagePeriodDuration,
                    cycleRegularity = regularity,
                    predictionMethod = method,
                    reminderEnabled = bundle.settings.reminderEnabled
                )
            )

            for (p in bundle.periods) {
                val start = LocalDate.parse(p.startDate)
                val end = p.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
                val flow = runCatching { FlowIntensity.valueOf(p.flowIntensity) }
                    .getOrDefault(FlowIntensity.MEDIUM)
                val res = addPeriod(start, end, flow, p.notes)
                if (res is OperationResult.Success) {
                    importedCount++
                }
            }

            for (s in bundle.symptoms) {
                val date = LocalDate.parse(s.date)
                val type = runCatching { SymptomType.valueOf(s.symptomType) }.getOrNull() ?: continue
                val intensity = runCatching { SymptomIntensity.valueOf(s.symptomIntensity) }
                    .getOrDefault(SymptomIntensity.MILD)
                upsertSymptom(date, type, intensity, s.notes)
                importedCount++
            }

            for (w in bundle.dailyWellness) {
                val date = LocalDate.parse(w.date)
                val appetite = w.appetite?.let { runCatching { AppetiteLevel.valueOf(it) }.getOrNull() }
                val flow = w.flowIntensity?.let { runCatching { FlowIntensity.valueOf(it) }.getOrNull() }
                upsertDailyWellness(date, w.sleepQuality, w.energyLevel, appetite, flow, w.notes)
                importedCount++
            }

            OperationResult.Success(importedCount)
        } catch (e: Exception) {
            OperationResult.Error("Invalid CycleCare backup file: ${e.message ?: "parse error"}")
        }
    }

    suspend fun deleteAllHealthRecords() {
        periodDao.deleteAllPeriods()
        symptomDao.deleteAllSymptoms()
        wellnessDao.deleteAllWellness()
    }

    suspend fun resetApplicationData() {
        deleteAllHealthRecords()
        reminderDao.deleteAllReminders()
        settingsDao.deleteAll()
        preferencesDao.deleteAll()
        ensureDefaultsInitialized()
    }

    private fun csvEscape(input: String): String {
        val cleaned = input.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"" + cleaned.replace("\"", "\"\"") + "\""
        } else {
            cleaned
        }
    }
}
