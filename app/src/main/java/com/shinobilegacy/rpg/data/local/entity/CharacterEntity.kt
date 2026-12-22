package com.shinobilegacy.rpg.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank

@Entity(
    tableName = "characters",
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
data class CharacterEntity(
    @PrimaryKey val characterId: String,
    val worldStateId: String,
    val firstName: String,
    val surname: String,
    @ColumnInfo(defaultValue = "Unspecified")
    val gender: String = "Unspecified",
    @ColumnInfo(defaultValue = "")
    val appearanceDescription: String = "",
    @ColumnInfo(defaultValue = "Determined")
    val personality: String = "Determined",
    @ColumnInfo(defaultValue = "")
    val birthplace: String = "",
    val clanId: String,
    val clanName: String,
    @ColumnInfo(defaultValue = "0")
    val isCustomClan: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val customClanTradition: String = "",
    @ColumnInfo(defaultValue = "ordinary_civilian")
    val backgroundId: String = "ordinary_civilian",
    @ColumnInfo(defaultValue = "Ordinary Civilian Family")
    val backgroundName: String = "Ordinary Civilian Family",
    @ColumnInfo(defaultValue = "")
    val familyHistory: String = "",
    val bloodlineId: String? = null,
    @ColumnInfo(defaultValue = "NONE")
    val bloodlineStatus: BloodlineStatus = BloodlineStatus.NONE,
    val villageId: String,
    val villageName: String,
    @ColumnInfo(defaultValue = "0")
    val villageReputation: Int = 0,
    @ColumnInfo(defaultValue = "konohagakure")
    val currentLocationId: String = "konohagakure",
    val currentLocation: String,
    @ColumnInfo(defaultValue = "0")
    val isRogue: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val bountyRyo: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val wantedLevel: Int = 0,
    val ageYears: Int,
    val rank: NinjaRank,
    val level: Int,
    val experience: Long,
    val currentHealth: Int,
    val maxHealth: Int,
    val currentChakra: Int,
    val maxChakra: Int,
    val currentStamina: Int,
    val maxStamina: Int,
    val ryo: Long,
    val isAlive: Boolean,
    val currentActivity: String
)
