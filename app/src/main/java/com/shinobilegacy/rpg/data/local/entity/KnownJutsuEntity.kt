package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "known_jutsu",
    primaryKeys = ["characterId", "jutsuId"],
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["characterId"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class KnownJutsuEntity(
    val characterId: String,
    val jutsuId: String,
    val masteryLevel: Int = 1,
    val learnedAtEpochMs: Long
)
