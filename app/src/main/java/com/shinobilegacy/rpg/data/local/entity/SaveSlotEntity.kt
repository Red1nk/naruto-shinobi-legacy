package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus

@Entity(
    tableName = "save_slots",
    foreignKeys = [
        ForeignKey(
            entity = WorldStateEntity::class,
            parentColumns = ["worldStateId"],
            childColumns = ["worldStateId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["characterId"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["worldStateId"]),
        Index(value = ["characterId"], unique = true)
    ]
)
data class SaveSlotEntity(
    @PrimaryKey val slotId: String,
    val slotName: String,
    val worldStateId: String,
    val characterId: String,
    val status: SaveSlotStatus,
    val createdAtEpochMs: Long,
    val lastSavedAtEpochMs: Long,
    val schemaVersion: Int,
    val deathSealed: Boolean
)
