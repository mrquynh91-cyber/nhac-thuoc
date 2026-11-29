package com.medlens.ai.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.medlens.ai.MedLensApplication
import com.medlens.ai.data.IntakeStatus
import com.medlens.ai.data.LocalMedicalStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MedicationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduledTime = intent.getStringExtra(MedicationNotificationHelper.EXTRA_SCHEDULED_TIME)
            ?: return
        val isSnooze = intent.getBooleanExtra(MedicationReminderScheduler.EXTRA_IS_SNOOZE, false)

        val appCtx = context.applicationContext
        val wakeLock = runCatching {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "medlens:medication_alarm")?.apply {
                setReferenceCounted(false)
                acquire(25_000L)
            }
        }.getOrNull()

        val store = (appCtx as? MedLensApplication)?.localStore
            ?: LocalMedicalStore(appCtx)
        val scheduler = MedicationReminderScheduler(appCtx)

        // First auto-complete any medication courses whose durationDays has finished!
        val expiredNow = store.autoCompleteExpiredReminders()
        if (expiredNow.isNotEmpty()) {
            scheduler.rescheduleAll(store.reminders.value)
            MedicationNotificationHelper.showCourseCompletedNotification(appCtx, expiredNow)
        }

        val matchingReminders = store.reminders.value
            .filter { it.isActive && it.times.contains(scheduledTime) }

        if (matchingReminders.isNotEmpty()) {
            if (!isSnooze) {
                scheduler.markSlotFiredToday(scheduledTime)
            }
            MedicationNotificationHelper.showGroupedReminderNotification(
                context = appCtx,
                scheduledTime = scheduledTime,
                remindersInSlot = matchingReminders,
                isDemoTest = false
            )
        }

        if (!isSnooze && matchingReminders.isNotEmpty()) {
            scheduler.scheduleTimeSlot(
                timeStr = scheduledTime,
                forceNextDay = true
            )
        }

        val settings = store.settings.value
        val shouldSendDueTelegram = matchingReminders.isNotEmpty() &&
            settings.telegramEnabled &&
            settings.telegramNotifyOnDue &&
            settings.hasTelegramConfigured
        val shouldSendCompletedTelegram = expiredNow.isNotEmpty() &&
            settings.telegramEnabled &&
            settings.hasTelegramConfigured

        if (shouldSendDueTelegram || shouldSendCompletedTelegram) {
            val profileMap = store.profiles.value.associateBy { it.id }
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (shouldSendCompletedTelegram) {
                        TelegramNotifier.sendCourseCompletedNotification(
                            settings = settings,
                            completedReminders = expiredNow,
                            profileMap = profileMap
                        )
                    }
                    if (shouldSendDueTelegram) {
                        TelegramNotifier.sendDueMedicationReminder(
                            settings = settings,
                            scheduledTime = scheduledTime,
                            reminders = matchingReminders,
                            profileMap = profileMap,
                            isDemoTest = false
                        )
                    }
                } finally {
                    runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                    pendingResult.finish()
                }
            }
        } else {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
        }
    }
}

class MedicationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduledTime = intent.getStringExtra(MedicationNotificationHelper.EXTRA_SCHEDULED_TIME)
            ?: return
        val notificationId = intent.getIntExtra(MedicationNotificationHelper.EXTRA_NOTIFICATION_ID, 0)

        val appCtx = context.applicationContext
        val store = (appCtx as? MedLensApplication)?.localStore
            ?: LocalMedicalStore(appCtx)
        val settings = store.settings.value
        val profileMap = store.profiles.value.associateBy { it.id }
        val matching = store.reminders.value.filter { it.isActive && it.times.contains(scheduledTime) }

        when (intent.action) {
            MedicationNotificationHelper.ACTION_MARK_GROUP_TAKEN -> {
                matching.forEach { reminder ->
                    store.logMedicationIntake(
                        reminderId = reminder.id,
                        medicationName = reminder.medicationName,
                        scheduledTime = scheduledTime,
                        status = IntakeStatus.TAKEN,
                        profileId = reminder.profileId
                    )
                }
                val completedNow = store.checkAndCompleteFinalDayReminders(matching.map { it.id })
                if (completedNow.isNotEmpty()) {
                    MedicationReminderScheduler(appCtx).rescheduleAll(store.reminders.value)
                    MedicationNotificationHelper.showCourseCompletedNotification(appCtx, completedNow)
                }
                val shouldSendTaken = matching.isNotEmpty() &&
                    settings.telegramEnabled &&
                    settings.telegramNotifyOnTaken &&
                    settings.hasTelegramConfigured
                val shouldSendCompleted = completedNow.isNotEmpty() &&
                    settings.telegramEnabled &&
                    settings.hasTelegramConfigured

                if (shouldSendTaken || shouldSendCompleted) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            if (shouldSendTaken) {
                                TelegramNotifier.sendDoseTakenConfirmation(
                                    settings = settings,
                                    scheduledTime = scheduledTime,
                                    takenReminders = matching,
                                    profileMap = profileMap
                                )
                            }
                            if (shouldSendCompleted) {
                                TelegramNotifier.sendCourseCompletedNotification(
                                    settings = settings,
                                    completedReminders = completedNow,
                                    profileMap = profileMap
                                )
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            MedicationNotificationHelper.ACTION_SNOOZE_GROUP_15 -> {
                MedicationReminderScheduler(appCtx).scheduleGroupSnooze(
                    scheduledTime = scheduledTime,
                    delayMinutes = 15
                )
                if (settings.telegramEnabled &&
                    settings.telegramNotifyOnSnoozeOrSkip &&
                    settings.hasTelegramConfigured
                ) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            TelegramNotifier.sendDoseSnoozedOrSkippedAlert(
                                settings = settings,
                                scheduledTime = scheduledTime,
                                reminders = matching,
                                profileMap = profileMap,
                                isSnooze = true,
                                delayMinutes = 15
                            )
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }

        if (notificationId != 0) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in allowedActions) return

        val appCtx = context.applicationContext
        val store = (appCtx as? MedLensApplication)?.localStore
            ?: LocalMedicalStore(appCtx)
        MedicationReminderScheduler(appCtx).rescheduleAll(store.reminders.value)
    }
}
