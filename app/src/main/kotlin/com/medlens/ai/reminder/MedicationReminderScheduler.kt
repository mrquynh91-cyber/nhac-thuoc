package com.medlens.ai.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.medlens.ai.MainActivity
import com.medlens.ai.data.LocalMedicalStore
import com.medlens.ai.data.MedicationReminder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MedicationReminderScheduler(private val context: Context) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val prefs = context.getSharedPreferences("medlens_alarm_slots", Context.MODE_PRIVATE)

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
    }

    fun markSlotFiredToday(timeStr: String) {
        val today = LocalMedicalStore.todayDateKey()
        prefs.edit().putString("${KEY_LAST_FIRED_PREFIX}${timeStr.trim()}", today).apply()
    }

    fun wasSlotFiredToday(timeStr: String): Boolean {
        val today = LocalMedicalStore.todayDateKey()
        return prefs.getString("${KEY_LAST_FIRED_PREFIX}${timeStr.trim()}", null) == today
    }

    /**
     * Groups all active reminders by unique HH:mm time slot so multiple medications
     * taken at the same meal/hour fire ONE single grouped alarm & checklist popup!
     */
    fun rescheduleAll(reminders: List<MedicationReminder>) {
        val oldSlots = prefs.getStringSet(KEY_SCHEDULED_SLOTS, emptySet()).orEmpty()
        val activeSlots = reminders
            .filter { it.isActive }
            .flatMap { it.times }
            .map { it.trim() }
            .filter { parseTime(it) != null }
            .toSet()

        // Cancel slots that no longer have active medications
        (oldSlots - activeSlots).forEach { removedSlot ->
            cancelTimeSlot(removedSlot)
        }

        // Schedule 1 grouped daily alarm per unique active HH:mm slot
        activeSlots.forEach { slotTime ->
            val alreadyFiredToday = wasSlotFiredToday(slotTime)
            scheduleTimeSlot(slotTime, forceNextDay = alreadyFiredToday)
        }

        prefs.edit().putStringSet(KEY_SCHEDULED_SLOTS, activeSlots).apply()
    }

    fun scheduleTimeSlot(timeStr: String, forceNextDay: Boolean = false) {
        val (hour, minute) = parseTime(timeStr) ?: return
        val triggerAt = nextTriggerMillis(hour, minute, forceNextDay)
        val pendingIntent = buildSlotPendingIntent(timeStr)
        scheduleHighReliabilityAlarm(triggerAt, pendingIntent, timeStr)
    }

    fun cancelTimeSlot(timeStr: String) {
        alarmManager.cancel(buildSlotPendingIntent(timeStr))
    }

    fun scheduleGroupSnooze(
        scheduledTime: String,
        delayMinutes: Int = 15
    ) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra(MedicationNotificationHelper.EXTRA_SCHEDULED_TIME, scheduledTime)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val requestCode = ("snooze_slot_$scheduledTime").hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleHighReliabilityAlarm(triggerAt, pendingIntent, scheduledTime)
    }

    /**
     * Returns a friendly Vietnamese summary of the next upcoming alarm (e.g. "09:00 ngày mai (30/11)").
     */
    fun nextScheduledSummary(reminders: List<MedicationReminder>): String? {
        val slots = reminders
            .filter { it.isActive }
            .flatMap { it.times }
            .map { it.trim() }
            .distinct()
            .mapNotNull { slot ->
                val (h, m) = parseTime(slot) ?: return@mapNotNull null
                val nextMs = nextTriggerMillis(h, m, forceNextDay = wasSlotFiredToday(slot))
                slot to nextMs
            }
        val earliest = slots.minByOrNull { it.second } ?: return null
        val targetCal = Calendar.getInstance().apply { timeInMillis = earliest.second }
        val todayCal = Calendar.getInstance()
        val isToday = targetCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
        val datePart = if (isToday) {
            "hôm nay"
        } else {
            val fmt = SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(earliest.second))
            "ngày mai ($fmt)"
        }
        return "${earliest.first} $datePart"
    }

    private fun scheduleHighReliabilityAlarm(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        slotLabel: String
    ) {
        val canExact = canScheduleExactAlarms()
        if (canExact) {
            // setAlarmClock is Android's highest-priority alarm API:
            // wakes the device out of deep Doze mode & OEM battery savers at the EXACT minute!
            val showIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showPending = PendingIntent.getActivity(
                context,
                ("show_alarm_$slotLabel").hashCode(),
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockSet = runCatching {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
                alarmManager.setAlarmClock(info, pendingIntent)
                true
            }.getOrDefault(false)

            if (alarmClockSet) return

            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildSlotPendingIntent(timeStr: String): PendingIntent {
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra(MedicationNotificationHelper.EXTRA_SCHEDULED_TIME, timeStr)
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        val requestCode = ("alarm_slot_$timeStr").hashCode()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val KEY_SCHEDULED_SLOTS = "scheduled_time_slots"
        private const val KEY_LAST_FIRED_PREFIX = "last_fired_"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"

        fun parseTime(timeStr: String): Pair<Int, Int>? {
            val parts = timeStr.trim().split(":")
            if (parts.size != 2) return null
            val hour = parts[0].toIntOrNull() ?: return null
            val minute = parts[1].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            return hour to minute
        }

        fun nextTriggerMillis(hour: Int, minute: Int, forceNextDay: Boolean = false): Long {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (forceNextDay || !target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }
    }
}
