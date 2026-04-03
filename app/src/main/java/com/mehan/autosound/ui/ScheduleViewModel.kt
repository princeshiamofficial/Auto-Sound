package com.mehan.autosound.ui

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.mehan.autosound.data.AppDatabase
import com.mehan.autosound.data.ScheduleEntity
import com.mehan.autosound.worker.AlarmReceiver
import com.mehan.autosound.worker.SoundWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import java.util.Calendar

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val scheduleDao = database.scheduleDao()
    private val workManager = WorkManager.getInstance(application)
    private val alarmManager = application.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val schedules: StateFlow<List<Schedule>> = scheduleDao.getAllSchedules()
        .map { entities ->
            entities.map { it.toUiModel() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addSchedule(schedule: Schedule) {
        viewModelScope.launch {
            scheduleDao.insertSchedule(schedule.toEntity())
            if (schedule.enabled) {
                scheduleAlarms(schedule)
            }
        }
    }

    fun toggleSchedule(schedule: Schedule) {
        val updated = schedule.copy(enabled = !schedule.enabled)
        viewModelScope.launch {
            scheduleDao.insertSchedule(updated.toEntity())
            if (updated.enabled) {
                scheduleAlarms(updated)
            } else {
                cancelAlarms(updated)
            }
        }
    }

    fun deleteSchedule(schedule: Schedule) {
        viewModelScope.launch {
            scheduleDao.deleteSchedule(schedule.toEntity())
            cancelAlarms(schedule)
        }
    }

    private fun scheduleAlarms(schedule: Schedule) {
        // 1. Check if we should be active RIGHT NOW
        if (isCurrentTimeInSchedule(schedule)) {
            val immediateStartRequest = OneTimeWorkRequestBuilder<SoundWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setInputData(workDataOf("schedule_id" to schedule.id, "is_start" to true))
                .build()
            workManager.enqueue(immediateStartRequest)
        }

        // 2. Schedule Start Alarm
        setAlarm(schedule, isStart = true)
        // 3. Schedule End Alarm
        setAlarm(schedule, isStart = false)
    }

    private fun setAlarm(schedule: Schedule, isStart: Boolean) {
        val timeStr = if (isStart) schedule.startTime else schedule.endTime
        val calendar = getNextOccurrence(timeStr, schedule.selectedDays)
        
        val intent = Intent(getApplication(), AlarmReceiver::class.java).apply {
            putExtra("schedule_id", schedule.id)
            putExtra("is_start", isStart)
        }
        
        val requestCode = if (isStart) schedule.id.hashCode() else schedule.id.hashCode() + 1
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarms(schedule: Schedule) {
        val intent = Intent(getApplication(), AlarmReceiver::class.java)
        
        val startPI = PendingIntent.getBroadcast(
            getApplication(),
            schedule.id.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (startPI != null) alarmManager.cancel(startPI)

        val endPI = PendingIntent.getBroadcast(
            getApplication(),
            schedule.id.hashCode() + 1,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (endPI != null) alarmManager.cancel(endPI)
        
        workManager.cancelAllWorkByTag("start_${schedule.id}")
        workManager.cancelAllWorkByTag("end_${schedule.id}")
    }

    private fun isCurrentTimeInSchedule(schedule: Schedule): Boolean {
        val now = Calendar.getInstance()
        val currentDayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val dayMap = mapOf(
            0 to Calendar.MONDAY, 1 to Calendar.TUESDAY, 2 to Calendar.WEDNESDAY,
            3 to Calendar.THURSDAY, 4 to Calendar.FRIDAY, 5 to Calendar.SATURDAY, 6 to Calendar.SUNDAY
        )
        val mappedDay = dayMap.entries.find { it.value == currentDayOfWeek }?.key
        
        if (schedule.selectedDays.isNotEmpty() && !schedule.selectedDays.contains(mappedDay)) {
            return false
        }

        val (startHour, startMin) = parseTime(schedule.startTime)
        val (endHour, endMin) = parseTime(schedule.endTime)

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

        // Handle schedules that cross midnight
        return if (endTime.before(startTime)) {
            now.after(startTime) || now.before(endTime)
        } else {
            now.after(startTime) && now.before(endTime)
        }
    }

    private fun getNextOccurrence(timeStr: String, selectedDays: Set<Int>): Calendar {
        val (hour, minute) = parseTime(timeStr)
        val calendar = Calendar.getInstance()
        val now = Calendar.getInstance()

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
            
            if (selectedDays.contains(mappedDay)) {
                return calendar
            }
            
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

    private fun ScheduleEntity.toUiModel() = Schedule(
        id = id,
        name = name,
        mode = mode,
        startTime = startTime,
        endTime = endTime,
        selectedDays = selectedDays.split(",").filter { it.isNotEmpty() }.map { it.toInt() }.toSet(),
        enabled = enabled
    )

    private fun Schedule.toEntity() = ScheduleEntity(
        id = id,
        name = name,
        mode = mode,
        startTime = startTime,
        endTime = endTime,
        selectedDays = selectedDays.joinToString(","),
        enabled = enabled
    )
}
