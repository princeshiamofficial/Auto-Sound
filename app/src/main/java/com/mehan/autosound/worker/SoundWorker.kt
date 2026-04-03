package com.mehan.autosound.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.mehan.autosound.R
import com.mehan.autosound.data.AppDatabase
import com.mehan.autosound.ui.SoundMode

class SoundWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val scheduleId = inputData.getString("schedule_id") ?: return Result.failure()
        val isStart = inputData.getBoolean("is_start", true)
        
        val database = AppDatabase.getDatabase(applicationContext)
        val schedule = database.scheduleDao().getScheduleById(scheduleId)
        
        if (schedule == null || !schedule.enabled) {
            return Result.success()
        }

        // Show notification to ensure background execution on newer Android versions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            setForeground(createForegroundInfo(schedule.name, if (isStart) schedule.mode.label else "Normal"))
        }

        val audioManager = applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        try {
            if (isStart) {
                Log.d("SoundWorker", "Changing sound mode to ${schedule.mode} for ${schedule.name}")
                when (schedule.mode) {
                    SoundMode.SILENT -> audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
                    SoundMode.VIBRATE -> audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    SoundMode.SOUND -> audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                }
            } else {
                Log.d("SoundWorker", "Reverting sound mode to NORMAL for ${schedule.name}")
                audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }
        } catch (e: Exception) {
            Log.e("SoundWorker", "Error changing sound mode", e)
            return Result.retry()
        }

        return Result.success()
    }

    private fun createForegroundInfo(scheduleName: String, mode: String): ForegroundInfo {
        val channelId = "sound_worker_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Sound Automation",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("AutoSound Active")
            .setContentText("Setting $scheduleName to $mode")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(false) // Just a temporary notification
            .build()

        return ForegroundInfo(1, notification)
    }
}
