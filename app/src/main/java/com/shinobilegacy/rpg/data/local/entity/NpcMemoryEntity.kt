package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.NpcMemoryType

@Entity(
    tableName = "npc_memories",
    foreignKeys = [
        ForeignKey(
            entity = WorldStateEntity::class,
            parentColumns = ["worldStateId"],
            childColumns = ["worldStateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["worldStateId"]),
        Index(value = ["npcId"])
    ]
)
data class NpcMemoryEntity(
    @PrimaryKey val memoryId: String,
    val worldStateId: String,
    val npcId: String,
    val memoryType: NpcMemoryType,
    val summary: String,
    val inGameDate: String,
    val recordedAtEpochMs: Long
)
