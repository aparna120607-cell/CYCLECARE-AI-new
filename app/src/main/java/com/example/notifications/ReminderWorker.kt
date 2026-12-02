package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.database.CycleCareDatabase
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.preferences.CycleCarePreferencesDataStore
import com.example.domain.model.ReminderType
import com.example.domain.prediction.CyclePredictionEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = CycleCareDatabase.getInstance(applicationContext)
        val periods = db.periodDao().getAllPeriodsAsc()
        val settings = db.cycleSettingsDao().getSettings() ?: CycleSettingsEntity()
        if (!settings.reminderEnabled) return Result.success()

        val reminders = db.reminderDao().getAllReminders().filter { it.enabled }
        if (reminders.isEmpty()) return Result.success()

        val prefs = CycleCarePreferencesDataStore(applicationContext).preferencesFlow.first()
        val discreet = prefs.discreetNotifications
        val today = LocalDate.now()
        val nowTime = LocalTime.now()

        val analysis = CyclePredictionEngine.analyze(periods, settings, today)
        val todaySymptoms = db.symptomDao().observeSymptomsForDate(today).first()

        for (reminder in reminders) {
            val targetTime = parseTime(reminder.reminderTime)
            // Fire if current hour matches scheduled reminder window (within +/- 1 hour for periodic checks)
            // or if triggered as a scheduled one-time worker
            val isTriggeredByType = inputData.getString(KEY_REMINDER_TYPE) == reminder.reminderType.name
            val withinWindow = kotlin.math.abs(
                ChronoUnit.MINUTES.between(targetTime, nowTime)
            ) <= 60

            if (!isTriggeredByType && !withinWindow) continue

            when (reminder.reminderType) {
                ReminderType.UPCOMING_PERIOD -> {
                    val nextPred = analysis.nextPrediction
                    if (nextPred != null) {
                        val daysLeft = ChronoUnit.DAYS.between(today, nextPred.predictedStartDate).toInt()
                        if (daysLeft in 1..2) {
                            NotificationHelper.showReminderNotification(
                                context = applicationContext,
                                notificationId = NotificationHelper.NOTIFICATION_ID_UPCOMING_PERIOD,
                                title = "Upcoming Estimated Period",
                                body = "Your next cycle is estimated to start in $daysLeft day(s).",
                                discreetMode = discreet
                            )
                        }
                    }
                }
                ReminderType.DAILY_SYMPTOM -> {
                    if (todaySymptoms.isEmpty()) {
                        NotificationHelper.showReminderNotification(
                            context = applicationContext,
                            notificationId = NotificationHelper.NOTIFICATION_ID_DAILY_SYMPTOM,
                            title = "Daily Symptom Check-In",
                            body = "Take a moment to log how you feel today.",
                            discreetMode = discreet
                        )
                    }
                }
                ReminderType.PERIOD_CONFIRMATION -> {
                    if (analysis.needsPeriodStartConfirmation) {
                        NotificationHelper.showReminderNotification(
                            context = applicationContext,
                            notificationId = NotificationHelper.NOTIFICATION_ID_PERIOD_CONFIRMATION,
                            title = "Confirm Period Start",
                            body = "Did your period start as estimated? Tap to confirm or update.",
                            discreetMode = discreet
                        )
                    }
                }
                ReminderType.CUSTOM -> {
                    val customText = reminder.customLabel.ifBlank { "Personal wellness reminder" }
                    NotificationHelper.showReminderNotification(
                        context = applicationContext,
                        notificationId = NotificationHelper.NOTIFICATION_ID_CUSTOM + reminder.id.toInt(),
                        title = "CycleCare Personal Reminder",
                        body = customText,
                        discreetMode = discreet
                    )
                }
            }
        }

        // Re-enqueue next scheduled run for single-shot reminders so daily cadence continues accurately
        ReminderScheduler.scheduleAll(applicationContext, settings, reminders)
        return Result.success()
    }

    private fun parseTime(hhMm: String): LocalTime {
        return runCatching {
            val parts = hhMm.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        }.getOrDefault(LocalTime.of(9, 0))
    }

    companion object {
        const val KEY_REMINDER_TYPE = "reminder_type"
    }
}
