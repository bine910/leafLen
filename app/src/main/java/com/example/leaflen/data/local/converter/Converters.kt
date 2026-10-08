package com.example.leaflen.data.local.converter

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromStringList(value: List<String>?):
            String=value?.joinToString(SEPARATOR)?:""
    @TypeConverter
    fun toStringList(value: String?):
            List<String> = if (value.isNullOrEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        const val SEPARATOR = "|"
    }
}