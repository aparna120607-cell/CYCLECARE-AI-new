package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.ThemeMode

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.SUNDAY,
    val notificationPreferences: String = "discreet=true,daysBeforePeriod=2",
    val privacyPreferences: String = "localOnly=true,keystoreEncryptedNotes=true,consentAccepted=false"
)
