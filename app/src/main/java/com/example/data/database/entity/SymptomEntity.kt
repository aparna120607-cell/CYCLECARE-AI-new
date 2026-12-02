package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import java.time.LocalDate

@Entity(
    tableName = "symptoms",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "symptomType"], unique = true)
    ]
)
data class SymptomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val symptomType: SymptomType,
    val symptomIntensity: SymptomIntensity = SymptomIntensity.MILD,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
