package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SaveBackupPayload(
    val backupFormatVersion: Int = 2,
    val exportedAtEpochMs: Long,
    val slotId: String,
    val slotName: String,
    val status: SaveSlotStatus,
    val deathSealed: Boolean,
    val worldStateId: String,
    val worldSeed: Long,
    val timelineName: String,
    val currentYear: Int,
    val currentMonth: Int,
    val currentDay: Int,
    val season: Season,
    val generationNumber: Int,
    val characterId: String,
    val firstName: String,
    val surname: String,
    val gender: String = "Unspecified",
    val appearanceDescription: String = "",
    val personality: String = "Determined",
    val birthplace: String = "",
    val clanId: String,
    val clanName: String,
    val isCustomClan: Boolean = false,
    val customClanTradition: String = "",
    val backgroundId: String = "ordinary_civilian",
    val backgroundName: String = "Ordinary Civilian Family",
    val familyHistory: String = "",
    val bloodlineId: String? = null,
    val bloodlineStatus: BloodlineStatus = BloodlineStatus.NONE,
    val villageId: String,
    val villageName: String,
    val villageReputation: Int = 0,
    val currentLocation: String,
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
    val currentActivity: String,
    val journalEntries: List<JournalBackupItem>
)

@Serializable
data class JournalBackupItem(
    val entryId: String,
    val category: JournalCategory,
    val title: String,
    val body: String,
    val inGameDate: String,
    val createdAtEpochMs: Long
)

@Serializable
data class SignedSaveBackup(
    val checksumSha256: String,
    val payloadJson: String
)

data class BackupFileSummary(
    val fileName: String,
    val absolutePath: String,
    val slotName: String,
    val exportedAtEpochMs: Long,
    val isIntegrityValid: Boolean
)
