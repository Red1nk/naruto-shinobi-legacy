package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "character_organizations",
    primaryKeys = ["characterId", "organizationId"],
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
data class CharacterOrganizationEntity(
    val characterId: String,
    val organizationId: String,
    val joinedAtInGameDate: String,
    val joinedAtEpochMs: Long
)
