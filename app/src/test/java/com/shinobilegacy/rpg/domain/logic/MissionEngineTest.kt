package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.MissionCategory
import com.shinobilegacy.rpg.domain.model.MissionDecisionChoice
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.MissionRank
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MissionEngineTest {

    private fun sampleGenin(isRogue: Boolean = false): CharacterEntity = CharacterEntity(
        characterId = "char-1",
        worldStateId = "world-1",
        firstName = "Sora",
        surname = "Nara",
        clanId = "nara",
        clanName = "Nara Clan",
        villageId = "konohagakure",
        villageName = "Hidden Leaf Village",
        currentLocationId = "konohagakure",
        currentLocation = "Hidden Leaf Village",
        isRogue = isRogue,
        ageYears = 13,
        rank = NinjaRank.GENIN,
        level = 5,
        experience = 0L,
        currentHealth = 110,
        maxHealth = 110,
        currentChakra = 95,
        maxChakra = 95,
        currentStamina = 110,
        maxStamina = 110,
        ryo = 300L,
        isAlive = true,
        currentActivity = "Active"
    )

    private val storyCh2 = MissionDefinition(
        id = "story_accord_ch2",
        title = "[Story Ch.2] Missing Envoy",
        description = "Rescue envoy",
        objectives = "Rescue",
        rank = MissionRank.B,
        category = MissionCategory.MAIN_STORY,
        minRank = NinjaRank.GENIN,
        minLevel = 5,
        locationName = "Three-Wolves Summit",
        participants = "Squad",
        ryoReward = 400L,
        xpReward = 250L,
        reputationReward = 10,
        riskLevel = "High",
        daysRequired = 2,
        storyArcId = "shattered_accord",
        storyChapter = 2,
        choices = listOf(
            MissionDecisionChoice(
                id = "rescue",
                label = "Extract envoy",
                statCheck = "speed",
                difficulty = 12,
                successNarrative = "Extracted!",
                failureNarrative = "Wounded!",
                bonusRyo = 100L,
                reputationDelta = 8
            )
        )
    )

    @Test
    fun checkEligibility_enforcesStoryOrderAndAllowsProgressAfterFailure() {
        val genin = sampleGenin(isRogue = false)
        assertNotNull("Chapter 2 must require Chapter 1 first", MissionEngine.checkEligibility(storyCh2, genin, emptyMap()))
        assertNull("Chapter 2 should unlock after Chapter 1 COMPLETED", MissionEngine.checkEligibility(storyCh2, genin, mapOf("story_accord_ch1" to MissionStatus.COMPLETED)))
        assertNull("Chapter 2 should also unlock after Chapter 1 FAILED (no repeating!)", MissionEngine.checkEligibility(storyCh2, genin, mapOf("story_accord_ch1" to MissionStatus.FAILED)))
        assertNotNull("Failed story chapter cannot be repeated", MissionEngine.checkEligibility(storyCh2, genin, mapOf("story_accord_ch2" to MissionStatus.FAILED)))

        val (failMod, failNote) = MissionEngine.storyBranchModifier(storyCh2, mapOf("story_accord_ch1" to MissionStatus.FAILED))
        assertEquals(2, failMod)
        assertTrue(failNote!!.contains("escaped Kannabi Crossing"))

        val (passMod, _) = MissionEngine.storyBranchModifier(storyCh2, mapOf("story_accord_ch1" to MissionStatus.COMPLETED))
        assertEquals(-1, passMod)

        val rogueMission = storyCh2.copy(id = "rogue_1", storyArcId = null, storyChapter = 0, isRogueOnly = true)
        assertNotNull("Loyal shinobi cannot take rogue-only contract", MissionEngine.checkEligibility(rogueMission, genin, emptyMap()))
        assertNull("Rogue shinobi can take rogue-only contract", MissionEngine.checkEligibility(rogueMission, sampleGenin(isRogue = true), emptyMap()))

        val regularMission = storyCh2.copy(id = "d_rank_patrol", storyArcId = null, storyChapter = 0, category = MissionCategory.ESCORT)
        assertNull("Unresolved regular mission should be eligible", MissionEngine.checkEligibility(regularMission, genin, emptyMap()))
        assertNotNull("Completed regular mission must NOT be repeatable", MissionEngine.checkEligibility(regularMission, genin, mapOf("d_rank_patrol" to MissionStatus.COMPLETED)))
        assertNotNull("Failed regular mission must NOT be repeatable", MissionEngine.checkEligibility(regularMission, genin, mapOf("d_rank_patrol" to MissionStatus.FAILED)))
    }

    @Test
    fun resolveChoice_appliesStatCheckAndRewards() {
        val genin = sampleGenin()
        val fastProg = CharacterProgressionEntity(characterId = genin.characterId, speed = 22)
        val res = MissionEngine.resolveChoice(storyCh2, storyCh2.choices.first(), genin, fastProg, random = Random(10))
        assertEquals(MissionStatus.COMPLETED, res.status)
        assertEquals(500L, res.ryoDelta)
        assertEquals(18, res.reputationDelta)
    }

    @Test
    fun generateSandboxMissions_isDeterministicAndAdaptsToRogueStatus() {
        val loyalA = MissionEngine.generateSandboxMissions(42L, 102, 4, 1, NinjaRank.GENIN, isRogue = false, locationName = "Hidden Leaf Village")
        val loyalB = MissionEngine.generateSandboxMissions(42L, 102, 4, 1, NinjaRank.GENIN, isRogue = false, locationName = "Hidden Leaf Village")
        assertEquals(3, loyalA.size)
        assertEquals(loyalA.map { it.title }, loyalB.map { it.title })

        val rogueContracts = MissionEngine.generateSandboxMissions(42L, 102, 4, 1, NinjaRank.GENIN, isRogue = true, locationName = "Whispering Cavern")
        assertTrue(rogueContracts.all { it.isRogueOnly })
    }
}
