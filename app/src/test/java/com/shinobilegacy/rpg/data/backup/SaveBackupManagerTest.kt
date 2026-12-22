package com.shinobilegacy.rpg.data.backup

import com.shinobilegacy.rpg.domain.model.JournalBackupItem
import com.shinobilegacy.rpg.domain.model.JournalCategory
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.SaveBackupPayload
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus
import com.shinobilegacy.rpg.domain.model.Season
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SaveBackupManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun samplePayload(): SaveBackupPayload = SaveBackupPayload(
        exportedAtEpochMs = 1_700_000_000_000L,
        slotId = "slot-1",
        slotName = "Renji Tanaka (Hidden Leaf Village)",
        status = SaveSlotStatus.ACTIVE,
        deathSealed = false,
        worldStateId = "world-1",
        worldSeed = 424242L,
        timelineName = "Alternate Shinobi Era — Shattered Accord",
        currentYear = 102,
        currentMonth = 4,
        currentDay = 1,
        season = Season.SPRING,
        generationNumber = 1,
        characterId = "char-1",
        firstName = "Renji",
        surname = "Tanaka",
        clanId = "clanless",
        clanName = "Clanless",
        villageId = "konohagakure",
        villageName = "Hidden Leaf Village",
        currentLocation = "Konoha Academy Courtyard",
        ageYears = 12,
        rank = NinjaRank.ACADEMY_STUDENT,
        level = 1,
        experience = 0L,
        currentHealth = 100,
        maxHealth = 100,
        currentChakra = 80,
        maxChakra = 80,
        currentStamina = 100,
        maxStamina = 100,
        ryo = 250L,
        isAlive = true,
        currentActivity = "Enrolled at Konoha Academy Courtyard",
        journalEntries = listOf(
            JournalBackupItem(
                entryId = "j-1",
                category = JournalCategory.CHRONICLE,
                title = "A New Shinobi Path Begins",
                body = "Entered the academy.",
                inGameDate = "Year 102, Month 4, Day 1 (Spring)",
                createdAtEpochMs = 1_700_000_000_000L
            )
        )
    )

    @Test
    fun writeAndReadBackup_roundTripsWithValidChecksum() {
        val manager = SaveBackupManager(tempFolder.newFolder("backups"))
        val payload = samplePayload()

        val file = manager.writeBackup(payload)
        assertTrue(file.exists())

        val result = manager.readAndVerifyBackup(file)
        assertTrue(result is BackupRestoreResult.Valid)
        val restored = (result as BackupRestoreResult.Valid).payload
        assertEquals(payload.characterId, restored.characterId)
        assertEquals(payload.worldSeed, restored.worldSeed)
        assertEquals(1, restored.journalEntries.size)
        assertEquals("A New Shinobi Path Begins", restored.journalEntries.first().title)
    }

    @Test
    fun readBackup_detectsTamperedFileAsCorrupted() {
        val manager = SaveBackupManager(tempFolder.newFolder("backups_tamper"))
        val file = manager.writeBackup(samplePayload())

        // Simulate tampering / save editing (changing ryo from 250 to 999999)
        val tampered = file.readText(Charsets.UTF_8).replace("250", "999999")
        file.writeText(tampered, Charsets.UTF_8)

        val result = manager.readAndVerifyBackup(file)
        assertTrue(result is BackupRestoreResult.Corrupted)

        val listing = manager.listBackups()
        assertEquals(1, listing.size)
        assertFalse(listing.first().isIntegrityValid)
    }
}
