package com.mehan.autosound.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.*
import com.mehan.autosound.data.AppDatabase
import com.mehan.autosound.data.ScheduleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduleId = intent.getStringExtra("schedule_id") ?: return
        val isStart = intent.getBooleanExtra("is_start", true)

        val workRequest = OneTimeWorkRequestBuilder<SoundWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(workDataOf("schedule_id" to scheduleId, "is_start" to isStart))
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
        
        // Re-schedule for the next occurrence (same time, next day/next selected day)
        reScheduleNext(context, scheduleId, isStart)
    }

    private fun reScheduleNext(context: Context, scheduleId: String, isStart: Boolean) {
        val database = AppDatabase.getDatabase(context)
        CoroutineScope(Dispatchers.IO).launch {
            val entity = database.scheduleDao().getScheduleById(scheduleId)
            if (entity != null && entity.enabled) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val timeStr = if (isStart) entity.startTime else entity.endTime
                
                val calendar = getNextOccurrence(timeStr, entity.selectedDays)
                
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("schedule_id", entity.id)
                    putExtra("is_start", isStart)
                }
                
                val requestCode = if (isStart) entity.id.hashCode() else entity.id.hashCode() + 1
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            }
        }
    }

    private fun getNextOccurrence(timeStr: String, selectedDaysStr: String): Calendar {
        val (hour, minute) = parseTime(timeStr)
        val calendar = Calendar.getInstance()
        val now = Calendar.getInstance()
        val selectedDays = selectedDaysStr.split(",").filter { it.isNotEmpty() }.map { it.toInt() }.toSet()

        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        // If it's today but already passed, move to tomorrow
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
