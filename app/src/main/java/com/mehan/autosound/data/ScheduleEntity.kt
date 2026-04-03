package com.mehan.autosound.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mehan.autosound.ui.SoundMode

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mode: SoundMode,
    val startTime: String,
    val endTime: String,
    val selectedDays: String, // Comma separated integers 0-6
    val enabled: Boolean
)
