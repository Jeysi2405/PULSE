package com.jeysi.pulse.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val defaultCycleLength: Int = 28,
    val defaultPeriodLength: Int = 5,
    val remindersEnabled: Boolean = false,
    val appLockEnabled: Boolean = false,
    val themeMode: String = "SYSTEM",
    val hasCompletedOnboarding: Boolean = false
)
