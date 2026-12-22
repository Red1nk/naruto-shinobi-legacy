package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.JournalCategory

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["characterId"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["characterId"]),
        Index(value = ["worldStateId"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val entryId: String,
    val worldStateId: String,
    val characterId: String,
    val category: JournalCategory,
    val title: String,
    val body: String,
    val inGameDate: String,
    val createdAtEpochMs: Long
)
