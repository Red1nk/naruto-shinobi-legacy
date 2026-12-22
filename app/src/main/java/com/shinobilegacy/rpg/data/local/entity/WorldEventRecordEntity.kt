package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.WorldEventCategory

@Entity(
    tableName = "world_event_records",
    foreignKeys = [
        ForeignKey(
            entity = WorldStateEntity::class,
            parentColumns = ["worldStateId"],
            childColumns = ["worldStateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["worldStateId"])]
)
data class WorldEventRecordEntity(
    @PrimaryKey val recordId: String,
    val worldStateId: String,
    val templateId: String,
    val title: String,
    val category: WorldEventCategory,
    val affectedVillageName: String,
    val description: String,
    val inGameDate: String,
    val recordedAtEpochMs: Long
)
