package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "village_states",
    primaryKeys = ["worldStateId", "villageId"],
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
data class VillageStateEntity(
    val worldStateId: String,
    val villageId: String,
    val villageName: String,
    val leaderTitle: String,
    val politicalTension: Int,
    val militaryStrength: Int,
    val resources: Int,
    val securityLevel: Int,
    val allianceStatus: String
)
