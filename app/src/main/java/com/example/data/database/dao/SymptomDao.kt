package com.example.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.database.entity.SymptomEntity
import com.example.domain.model.SymptomType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SymptomDao {
    @Query("SELECT * FROM symptoms ORDER BY date DESC, createdAt DESC")
    fun observeAllSymptoms(): Flow<List<SymptomEntity>>

    @Query("SELECT * FROM symptoms WHERE date = :date ORDER BY createdAt ASC")
    fun observeSymptomsForDate(date: LocalDate): Flow<List<SymptomEntity>>

    @Query("SELECT * FROM symptoms ORDER BY date DESC")
    suspend fun getAllSymptoms(): List<SymptomEntity>

    @Query("SELECT * FROM symptoms WHERE date = :date AND symptomType = :type LIMIT 1")
    suspend fun getSymptomForDateAndType(date: LocalDate, type: SymptomType): SymptomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSymptom(symptom: SymptomEntity): Long

    @Update
    suspend fun updateSymptom(symptom: SymptomEntity)

    @Query("DELETE FROM symptoms WHERE id = :id")
    suspend fun deleteSymptomById(id: Long)

    @Query("DELETE FROM symptoms WHERE date = :date AND symptomType = :type")
    suspend fun deleteSymptomForDateAndType(date: LocalDate, type: SymptomType)

    @Query("DELETE FROM symptoms WHERE date = :date")
    suspend fun deleteSymptomsForDate(date: LocalDate)

    @Query("DELETE FROM symptoms")
    suspend fun deleteAllSymptoms()
}
