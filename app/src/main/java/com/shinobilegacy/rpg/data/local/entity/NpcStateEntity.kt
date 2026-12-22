package com.shinobilegacy.rpg.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.shinobilegacy.rpg.domain.model.NinjaRank

@Entity(
    tableName = "npc_states",
    primaryKeys = ["worldStateId", "npcId"],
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
data class NpcStateEntity(
    val worldStateId: String,
    val npcId: String,
    val ageYears: Int,
    val rank: NinjaRank,
    val isAlive: Boolean = true,
    val statusNote: String = "Active",
    val friendship: Int = 10,
    val trust: Int = 10,
    val respect: Int = 10,
    val rivalry: Int = 0,
    val romance: Int = 0,
    val hostility: Int = 0,
    val isTeammate: Boolean = false,
    val isTeamSensei: Boolean = false,
    val teamSynergy: Int = 0,
    @ColumnInfo(defaultValue = "-999")
    val lastInteractedAbsDay: Int = -999
)
