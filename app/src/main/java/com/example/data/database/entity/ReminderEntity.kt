package com.example.data.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.ReminderType

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["reminderType"])]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reminderType: ReminderType,
    val reminderTime: String, // HH:mm 24-hour format
    val enabled: Boolean = false,
    val customLabel: String = ""
)
