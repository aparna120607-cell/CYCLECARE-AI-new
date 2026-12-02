package com.example.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.database.entity.PeriodEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PeriodDao {
    @Query("SELECT * FROM periods ORDER BY startDate DESC")
    fun observeAllPeriodsDesc(): Flow<List<PeriodEntity>>

    @Query("SELECT * FROM periods ORDER BY startDate ASC")
    fun observeAllPeriodsAsc(): Flow<List<PeriodEntity>>

    @Query("SELECT * FROM periods ORDER BY startDate ASC")
    suspend fun getAllPeriodsAsc(): List<PeriodEntity>

    @Query("SELECT * FROM periods WHERE id = :id")
    suspend fun getPeriodById(id: Long): PeriodEntity?

    @Query("SELECT * FROM periods WHERE startDate = :startDate LIMIT 1")
    suspend fun getPeriodByStartDate(startDate: LocalDate): PeriodEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPeriod(period: PeriodEntity): Long

    @Update
    suspend fun updatePeriod(period: PeriodEntity)

    @Query("DELETE FROM periods WHERE id = :id")
    suspend fun deletePeriodById(id: Long)

    @Query("DELETE FROM periods")
    suspend fun deleteAllPeriods()
}
