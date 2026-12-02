package com.example.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.ReminderEntity
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val PERIODIC_WORK_NAME = "cyclecare_reminder_periodic_check"

    fun scheduleAll(
        context: Context,
        settings: CycleSettingsEntity,
        reminders: List<ReminderEntity>
    ) {
        val workManager = WorkManager.getInstance(context)
        val activeReminders = reminders.filter { it.enabled }

        if (!settings.reminderEnabled || activeReminders.isEmpty()) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            reminders.forEach {
                workManager.cancelUniqueWork(uniqueNameFor(it))
            }
            return
        }

        // Periodic fallback evaluation every 6 hours
        val periodicRequest = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )

        // Exact-delay next-occurrence work for each enabled reminder
        val now = LocalDateTime.now()
        activeReminders.forEach { reminder ->
            val targetTime = parseTime(reminder.reminderTime)
            var nextRun = now.toLocalDate().atTime(targetTime)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            val delayMillis = Duration.between(now, nextRun).toMillis().coerceAtLeast(1_000L)
            val input = Data.Builder()
                .putString(ReminderWorker.KEY_REMINDER_TYPE, reminder.reminderType.name)
                .build()
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build()
            workManager.enqueueUniqueWork(
                uniqueNameFor(reminder),
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        // Cancel disabled reminder workers
        reminders.filter { !it.enabled }.forEach {
            workManager.cancelUniqueWork(uniqueNameFor(it))
        }
    }

    private fun uniqueNameFor(reminder: ReminderEntity): String =
        "cyclecare_reminder_${reminder.reminderType.name}_${reminder.id}"

    private fun parseTime(hhMm: String): LocalTime {
        return runCatching {
            val parts = hhMm.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        }.getOrDefault(LocalTime.of(9, 0))
    }
}
