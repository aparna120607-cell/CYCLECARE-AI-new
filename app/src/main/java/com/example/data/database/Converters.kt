package com.example.data.database

import androidx.room.TypeConverter
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.CycleRegularity
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FlowIntensity
import com.example.domain.model.PredictionMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import com.example.domain.model.ThemeMode
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromFlowIntensity(value: FlowIntensity?): String? = value?.name

    @TypeConverter
    fun toFlowIntensity(value: String?): FlowIntensity? =
        value?.let { runCatching { FlowIntensity.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromCycleRegularity(value: CycleRegularity?): String? = value?.name

    @TypeConverter
    fun toCycleRegularity(value: String?): CycleRegularity? =
        value?.let { runCatching { CycleRegularity.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromPredictionMethod(value: PredictionMethod?): String? = value?.name

    @TypeConverter
    fun toPredictionMethod(value: String?): PredictionMethod? =
        value?.let { runCatching { PredictionMethod.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromSymptomType(value: SymptomType?): String? = value?.name

    @TypeConverter
    fun toSymptomType(value: String?): SymptomType? =
        value?.let { runCatching { SymptomType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromSymptomIntensity(value: SymptomIntensity?): String? = value?.name

    @TypeConverter
    fun toSymptomIntensity(value: String?): SymptomIntensity? =
        value?.let { runCatching { SymptomIntensity.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromAppetiteLevel(value: AppetiteLevel?): String? = value?.name

    @TypeConverter
    fun toAppetiteLevel(value: String?): AppetiteLevel? =
        value?.let { runCatching { AppetiteLevel.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromReminderType(value: ReminderType?): String? = value?.name

    @TypeConverter
    fun toReminderType(value: String?): ReminderType? =
        value?.let { runCatching { ReminderType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromThemeMode(value: ThemeMode?): String? = value?.name

    @TypeConverter
    fun toThemeMode(value: String?): ThemeMode? =
        value?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromFirstDayOfWeek(value: FirstDayOfWeekOption?): String? = value?.name

    @TypeConverter
    fun toFirstDayOfWeek(value: String?): FirstDayOfWeekOption? =
        value?.let { runCatching { FirstDayOfWeekOption.valueOf(it) }.getOrNull() }
}
