package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.FlowIntensity
import java.time.LocalDate

@Entity(
    tableName = "periods",
    indices = [Index(value = ["startDate"], unique = true)]
)
data class PeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val flowIntensity: FlowIntensity = FlowIntensity.MEDIUM,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
