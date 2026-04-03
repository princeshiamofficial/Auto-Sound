package com.mehan.autosound.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mehan.autosound.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            val database = AppDatabase.getDatabase(context)
            val scope = CoroutineScope(Dispatchers.IO)
            
            scope.launch {
                val schedules = database.scheduleDao().getAllSchedulesList()
                schedules.filter { it.enabled }.forEach { entity ->
                    ScheduleHelper.scheduleAlarms(context, entity)
                }
            }
        }
    }
}
