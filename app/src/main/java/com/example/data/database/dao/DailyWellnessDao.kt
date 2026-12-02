package com.example.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.database.entity.DailyWellnessEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyWellnessDao {
    @Query("SELECT * FROM daily_wellness ORDER BY date DESC")
    fun observeAllWellness(): Flow<List<DailyWellnessEntity>>

    @Query("SELECT * FROM daily_wellness WHERE date = :date LIMIT 1")
    fun observeWellnessForDate(date: LocalDate): Flow<DailyWellnessEntity?>

    @Query("SELECT * FROM daily_wellness ORDER BY date DESC")
    suspend fun getAllWellness(): List<DailyWellnessEntity>

    @Query("SELECT * FROM daily_wellness WHERE date = :date LIMIT 1")
    suspend fun getWellnessForDate(date: LocalDate): DailyWellnessEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWellness(wellness: DailyWellnessEntity)

    @Query("DELETE FROM daily_wellness WHERE date = :date")
    suspend fun deleteWellnessForDate(date: LocalDate)

    @Query("DELETE FROM daily_wellness")
    suspend fun deleteAllWellness()
}
