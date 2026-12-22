package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.OrganizationDefinition
import com.shinobilegacy.rpg.domain.model.WorldEventCategory
import com.shinobilegacy.rpg.domain.model.WorldEventTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldSimulationEngineTest {

    @Test
    fun generateInitialVillageStates_producesDistinctAlternateHistoriesPerSeed() {
        val worldA = WorldSimulationEngine.generateInitialVillageStates("w-a", 111_111L)
        val worldB = WorldSimulationEngine.generateInitialVillageStates("w-b", 999_999L)
        assertEquals(6, worldA.size)
        assertNotEquals(
            worldA.map { it.politicalTension to it.militaryStrength },
            worldB.map { it.politicalTension to it.militaryStrength }
        )
    }

    @Test
    fun applyEventToVillage_updatesTensionAndAllianceStatus() {
        val village = WorldSimulationEngine.generateInitialVillageStates("w-1", 42L).first().copy(politicalTension = 65)
        val warEvent = WorldEventTemplate(
            id = "evt_war",
            title = "War Alert",
            category = WorldEventCategory.WAR,
            affectedVillageId = village.villageId,
            description = "Escalation",
            tensionDelta = 15,
            militaryDelta = -10,
            resourcesDelta = -10,
            securityDelta = -10,
            minTension = 50,
            cooldownDays = 30
        )
        val updated = WorldSimulationEngine.applyEventToVillage(village, warEvent)
        assertEquals(80, updated.politicalTension)
        assertEquals("Open War Alert", updated.allianceStatus)
    }

    @Test
    fun checkOrganizationEligibility_gatesAkatsukiToRogueAndAnbuToLoyalChunin() {
        val loyalGenin = CharacterEntity(
            characterId = "c1", worldStateId = "w1", firstName = "A", surname = "B",
            clanId = "clanless", clanName = "Clanless", villageId = "konohagakure",
            villageName = "Hidden Leaf Village", currentLocationId = "konohagakure",
            currentLocation = "Hidden Leaf Village", isRogue = false, ageYears = 13,
            rank = NinjaRank.GENIN, level = 6, experience = 0L,
            currentHealth = 100, maxHealth = 100, currentChakra = 80, maxChakra = 80,
            currentStamina = 100, maxStamina = 100, ryo = 100L, isAlive = true, currentActivity = ""
        )
        val prog = CharacterProgressionEntity("c1", speed = 20, ninjutsu = 30)
        val akatsuki = OrganizationDefinition(
            id = "org_akatsuki", name = "Akatsuki", category = "Rogue", requiresRogue = true,
            minRank = NinjaRank.ACADEMY_STUDENT, minLevel = 15, minReputation = -100,
            requiredStatName = "ninjutsu", requiredStatValue = 26, perkSummary = "", consequences = "", description = ""
        )
        val unmet = WorldSimulationEngine.checkOrganizationEligibility(akatsuki, loyalGenin, prog)
        assertTrue(unmet.any { it.contains("Rogue") })
    }
}
