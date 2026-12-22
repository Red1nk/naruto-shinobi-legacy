package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.FamilyRelation

@Entity(
    tableName = "family_members",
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
        Index(value = ["parentCharacterId"])
    ]
)
data class FamilyMemberEntity(
    @PrimaryKey val memberId: String,
    val worldStateId: String,
    val parentCharacterId: String,
    val name: String,
    val relation: FamilyRelation,
    val clanName: String,
    val bloodlineId: String?,
    val ageYears: Int,
    val birthInGameDate: String,
    val legacyNote: String,
    val createdAtEpochMs: Long
)
