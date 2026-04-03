package com.mehan.autosound.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.*
import com.mehan.autosound.data.ScheduleEntity
import com.mehan.autosound.ui.Schedule
import java.util.*
import java.util.concurrent.TimeUnit

object ScheduleHelper {

    fun scheduleAlarms(context: Context, schedule: ScheduleEntity) {
        if (!schedule.enabled) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 1. Immediate check
        if (isCurrentTimeInSchedule(schedule)) {
            val immediateStartRequest = OneTimeWorkRequestBuilder<SoundWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setInputData(workDataOf("schedule_id" to schedule.id, "is_start" to true))
                .build()
            WorkManager.getInstance(context).enqueue(immediateStartRequest)
        }

        // 2. Schedule Start Alarm
        setAlarm(context, alarmManager, schedule, isStart = true)
        // 3. Schedule End Alarm
        setAlarm(context, alarmManager, schedule, isStart = false)
    }

    private fun setAlarm(context: Context, alarmManager: AlarmManager, schedule: ScheduleEntity, isStart: Boolean) {
        val timeStr = if (isStart) schedule.startTime else schedule.endTime
        val calendar = getNextOccurrence(timeStr, schedule.selectedDays)
        
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("schedule_id", schedule.id)
            putExtra("is_start", isStart)
        }
        
        val requestCode = if (isStart) schedule.id.hashCode() else schedule.id.hashCode() + 1
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
    }

    fun cancelAlarms(context: Context, scheduleId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        
        val startPI = PendingIntent.getBroadcast(
            context,
            scheduleId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (startPI != null) alarmManager.cancel(startPI)

        val endPI = PendingIntent.getBroadcast(
            context,
            scheduleId.hashCode() + 1,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (endPI != null) alarmManager.cancel(endPI)
    }

    fun isCurrentTimeInSchedule(entity: ScheduleEntity): Boolean {
        val now = Calendar.getInstance()
        val currentDayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val dayMap = mapOf(
            0 to Calendar.MONDAY, 1 to Calendar.TUESDAY, 2 to Calendar.WEDNESDAY,
            3 to Calendar.THURSDAY, 4 to Calendar.FRIDAY, 5 to Calendar.SATURDAY, 6 to Calendar.SUNDAY
        )
        val selectedDays = entity.selectedDays.split(",").filter { it.isNotEmpty() }.map { it.toInt() }.toSet()
        val mappedDay = dayMap.entries.find { it.value == currentDayOfWeek }?.key
        
        if (selectedDays.isNotEmpty() && !selectedDays.contains(mappedDay)) {
            return false
        }

        val (startHour, startMin) = parseTime(entity.startTime)
        val (endHour, endMin) = parseTime(entity.endTime)

        val startTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startHour)
            set(Calendar.MINUTE, startMin)
            set(Calendar.SECOND, 0)
        }

        val endTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, endHour)
            set(Calendar.MINUTE, endMin)
            set(Calendar.SECOND, 0)
        }

        return if (endTime.before(startTime)) {
            now.after(startTime) || now.before(endTime)
        } else {
            now.after(startTime) && now.before(endTime)
        }
    }

    fun getNextOccurrence(timeStr: String, selectedDaysStr: String): Calendar {
        val (hour, minute) = parseTime(timeStr)
        val calendar = Calendar.getInstance()
        val now = Calendar.getInstance()
        val selectedDays = selectedDaysStr.split(",").filter { it.isNotEmpty() }.map { it.toInt() }.toSet()

        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        if (calendar.before(now)) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        if (selectedDays.isEmpty()) return calendar

        val dayMap = mapOf(0 to Calendar.MONDAY, 1 to Calendar.TUESDAY, 2 to Calendar.WEDNESDAY, 3 to Calendar.THURSDAY, 4 to Calendar.FRIDAY, 5 to Calendar.SATURDAY, 6 to Calendar.SUNDAY)

        var daysAdded = 0
        while (daysAdded < 8) {
            val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val mappedDay = dayMap.entries.find { it.value == currentDayOfWeek }?.key
            if (selectedDays.contains(mappedDay)) return calendar
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            daysAdded++
        }
        return calendar
    }

    private fun parseTime(timeStr: String): Pair<Int, Int> {
        val parts = timeStr.split(" ")
        val timeParts = parts[0].split(":")
        var hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        val amPm = parts[1]
        if (amPm == "PM" && hour != 12) hour += 12
        if (amPm == "AM" && hour == 12) hour = 0
        return Pair(hour, minute)
    }
}
