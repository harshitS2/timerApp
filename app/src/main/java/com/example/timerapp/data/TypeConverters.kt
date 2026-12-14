package com.example.timerapp.data

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class TypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromLapList(value: List<LapTime>?): String {
        return gson.toJson(value ?: emptyList<LapTime>())
    }

    @TypeConverter
    fun toLapList(value: String?): List<LapTime> {
        val type = TypeToken.getParameterized(List::class.java, LapTime::class.java).type
        return gson.fromJson<List<LapTime>>(value ?: "[]", type) ?: emptyList()
    }
}