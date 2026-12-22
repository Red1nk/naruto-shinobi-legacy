package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.Season

@Entity(tableName = "world_states")
data class WorldStateEntity(
    @PrimaryKey val worldStateId: String,
    val worldSeed: Long,
    val timelineName: String,
    val currentYear: Int,
    val currentMonth: Int,
    val currentDay: Int,
    val season: Season,
    val generationNumber: Int,
    val createdAtEpochMs: Long
)
