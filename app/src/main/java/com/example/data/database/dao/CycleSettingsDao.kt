package com.example.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.database.entity.CycleSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleSettingsDao {
    @Query("SELECT * FROM cycle_settings WHERE id = 1")
    fun observeSettings(): Flow<CycleSettingsEntity?>

    @Query("SELECT * FROM cycle_settings WHERE id = 1")
    suspend fun getSettings(): CycleSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: CycleSettingsEntity)

    @Query("DELETE FROM cycle_settings")
    suspend fun deleteAll()
}
