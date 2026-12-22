package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.MissionRank
import com.shinobilegacy.rpg.domain.model.MissionStatus

@Entity(
    tableName = "mission_records",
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
data class MissionRecordEntity(
    @PrimaryKey val recordId: String,
    val characterId: String,
    val missionId: String,
    val missionTitle: String,
    val rank: MissionRank,
    val status: MissionStatus,
    val decisionTaken: String,
    val outcomeSummary: String,
    val inGameDate: String,
    val recordedAtEpochMs: Long
)
