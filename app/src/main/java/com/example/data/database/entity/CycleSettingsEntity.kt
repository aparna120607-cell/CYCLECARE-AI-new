package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.CycleRegularity
import com.example.domain.model.PredictionMethod

@Entity(tableName = "cycle_settings")
data class CycleSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val averageCycleLength: Int = 28,
    val averagePeriodDuration: Int = 5,
    val cycleRegularity: CycleRegularity = CycleRegularity.NOT_SURE,
    val predictionMethod: PredictionMethod = PredictionMethod.MEDIAN_RECENT,
    val reminderEnabled: Boolean = true
)
