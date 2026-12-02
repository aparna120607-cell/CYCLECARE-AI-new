package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.FlowIntensity
import java.time.LocalDate

@Entity(tableName = "daily_wellness")
data class DailyWellnessEntity(
    @PrimaryKey val date: LocalDate,
    val sleepQuality: Int? = null, // 1..5
    val energyLevel: Int? = null,  // 1..5
    val appetite: AppetiteLevel? = null,
    val flowIntensity: FlowIntensity? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
