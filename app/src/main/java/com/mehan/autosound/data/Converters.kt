package com.mehan.autosound.data

import androidx.room.TypeConverter
import com.mehan.autosound.ui.SoundMode

class Converters {
    @TypeConverter
    fun fromSoundMode(value: SoundMode): String {
        return value.name
    }

    @TypeConverter
    fun toSoundMode(value: String): SoundMode {
        return SoundMode.valueOf(value)
    }
}
