package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.WorldCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifestyleEngineTest {

    @Test
    fun evaluateLifestyles_recognizesDistinctLoyalRogueAndMedicPaths() {
        val baseSession = ActiveSessionState(
            slotId = "s1", worldStateId = "w1", worldSeed = 1L, timelineName = "Alt",
            calendar = WorldCalendar(105, 4, 1, Season.SPRING), generationNumber = 1,
            characterId = "c1", firstName = "Ren", surname = "Sato", gender = "Male",
            appearanceDescription = "", personality = "Pragmatic", birthplace = "Konoha",
            clanId = "clanless", clanName = "Clanless", isCustomClan = false, customClanTradition = "",
            backgroundId = "orphan", backgroundName = "Orphan", familyHistory = "",
            bloodlineId = null, bloodlineStatus = BloodlineStatus.NONE,
            villageId = "konohagakure", villageName = "Hidden Leaf Village", villageReputation = 25,
            currentLocationId = "konohagakure", currentLocation = "Hidden Leaf Village",
            isRogue = false, bountyRyo = 0L, wantedLevel = 0, ageYears = 16,
            rank = NinjaRank.CHUNIN, level = 12, experience = 0L,
            currentHealth = 120, maxHealth = 120, currentChakra = 110, maxChakra = 110,
            currentStamina = 120, maxStamina = 120, ryo = 500L, isAlive = true,
            currentActivity = "", lastSavedAtEpochMs = 0L
        )
        val prog = CharacterProgressionEntity("c1", medicalNinjutsu = 24, completedMissionsCount = 7)
        val loyalResults = LifestyleEngine.evaluateLifestyles(baseSession, prog, setOf("org_medical_division"), discoveredLocationCount = 9)
        assertTrue(loyalResults.first { it.id == "path_loyal_pillar" }.achieved)
        assertTrue(loyalResults.first { it.id == "path_medic" }.achieved)
        assertTrue(loyalResults.first { it.id == "path_wanderer" }.achieved)

        val rogueSession = baseSession.copy(isRogue = true, bountyRyo = 2_000L, wantedLevel = 5)
        val rogueResults = LifestyleEngine.evaluateLifestyles(rogueSession, prog, setOf("org_akatsuki"), discoveredLocationCount = 4)
        assertTrue(rogueResults.first { it.id == "path_rogue" }.achieved)
        assertTrue(rogueResults.first { it.id == "path_criminal_org" }.achieved)
        assertEquals("Shadow Syndicate Operative", LifestyleEngine.currentEpithet(rogueResults, rogueSession))
    }
}
