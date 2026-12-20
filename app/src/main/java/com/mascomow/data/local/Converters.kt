package com.mascomow.data.local

import androidx.room.TypeConverter
import com.mascomow.data.local.entity.DogSize

/**
 * Room solo sabe guardar tipos básicos (números, texto...). Estos conversores le enseñan
 * a guardar el enum [DogSize] como texto ("PEQUENO", "MEDIANO", "GRANDE") y a recuperarlo.
 */
class Converters {

    @TypeConverter
    fun dogSizeToString(size: DogSize): String = size.name

    @TypeConverter
    fun stringToDogSize(value: String): DogSize = DogSize.valueOf(value)
}
