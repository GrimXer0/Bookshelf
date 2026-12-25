package com.bookshelf.data.local

import androidx.room.TypeConverter
import com.bookshelf.domain.model.ReadingStatus

/** Room type converters for domain enums. */
class Converters {

    @TypeConverter
    fun fromReadingStatus(status: ReadingStatus): String = status.name

    @TypeConverter
    fun toReadingStatus(value: String): ReadingStatus =
        runCatching { ReadingStatus.valueOf(value) }.getOrDefault(ReadingStatus.TO_READ)
}