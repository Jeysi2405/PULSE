package com.jeysi.pulse.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val date: String,
    val flowLevel: String? = null,
    val symptoms: String = "",
    val energyLevel: Int = 3,
    val sexActivity: String? = null
)
