package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NpcEngineTest {

    private val sampleDef = NpcDefinition(
        id = "npc_ren_hyuga",
        name = "Hyuga Ren",
        startingAge = 13,
        villageId = "konohagakure",
        clanName = "Hyuga Clan",
        startingRank = NinjaRank.GENIN,
        personality = "Composed",
        background = "Branch House prodigy",
        skills = listOf("Gentle Fist"),
        goals = "Master 64 Palms",
        fears = "Being sidelined",
        currentLocationName = "Hidden Leaf Village",
        isJoninSensei = false,
        isTeamEligible = true,
        greetingNeutral = "Keep your stance balanced.",
        greetingFriendly = "Good timing.",
        greetingHostile = "State your business quickly."
    )

    @Test
    fun applyInteraction_andMemoryAwareGreetingReactToInsultsAndFriendship() {
        val state0 = NpcStateEntity("world-1", sampleDef.id, 13, NinjaRank.GENIN)
        val day100 = NpcEngine.absoluteDay(102, 4, 5)

        val (afterInsult, _, _) = NpcEngine.applyInteraction(sampleDef, state0, NpcInteractionType.PROVOKE, currentAbsDay = day100, random = Random(1))
        assertTrue(afterInsult.hostility >= 24)
        assertEquals(day100, afterInsult.lastInteractedAbsDay)

        val insultMem = NpcMemoryEntity(
            memoryId = "m1",
            worldStateId = "world-1",
            npcId = sampleDef.id,
            memoryType = NpcMemoryType.INSULT,
            summary = "Provoked Hyuga Ren",
            inGameDate = "Year 102, Month 4, Day 5 (Spring)",
            recordedAtEpochMs = 1L
        )
        val greeting = NpcEngine.buildContextualGreeting(sampleDef, afterInsult.copy(hostility = 40), listOf(insultMem), 0)
        assertTrue(greeting.contains("State your business"))
        assertTrue(greeting.contains("sharp words"))
    }

    @Test
    fun validateInteraction_enforcesCooldownCostsAndRequirements() {
        val day100 = NpcEngine.absoluteDay(102, 4, 10)
        val stateFresh = NpcStateEntity("world-1", sampleDef.id, 13, NinjaRank.GENIN)

        // Insufficient Ryo blocks TALK_KINDLY
        val brokeCheck = NpcEngine.validateInteraction(13, 10L, 100, 0, sampleDef, stateFresh, NpcInteractionType.TALK_KINDLY, day100)
        assertNotNull(brokeCheck.errorMessage)

        // Sufficient Ryo passes TALK_KINDLY with 25 Ryo cost
        val mealCheck = NpcEngine.validateInteraction(13, 100L, 100, 0, sampleDef, stateFresh, NpcInteractionType.TALK_KINDLY, day100)
        assertNull(mealCheck.errorMessage)
        assertEquals(25L, mealCheck.ryoCost)

        // Exhaustion blocks RESPECTFUL_SPAR
        val tiredCheck = NpcEngine.validateInteraction(13, 100L, 10, 90, sampleDef, stateFresh, NpcInteractionType.RESPECTFUL_SPAR, day100)
        assertNotNull(tiredCheck.errorMessage)

        // Rivalry requires Respect 20+
        val rivalBlocked = NpcEngine.validateInteraction(13, 100L, 100, 0, sampleDef, stateFresh, NpcInteractionType.DECLARE_RIVALRY, day100)
        assertNotNull(rivalBlocked.errorMessage)

        // After interacting on day100, 7-day cooldown blocks spam on day103 and lifts on day107
        val (afterMeal, _, _) = NpcEngine.applyInteraction(sampleDef, stateFresh, NpcInteractionType.TALK_KINDLY, currentAbsDay = day100, random = Random(42))
        val spamCheck = NpcEngine.validateInteraction(13, 100L, 100, 0, sampleDef, afterMeal, NpcInteractionType.TALK_KINDLY, day100 + 3)
        assertNotNull(spamCheck.errorMessage)
        assertEquals(4, NpcEngine.cooldownDaysRemaining(afterMeal, day100 + 3))

        val afterCooldown = NpcEngine.validateInteraction(13, 100L, 100, 0, sampleDef, afterMeal, NpcInteractionType.TALK_KINDLY, day100 + 7)
        assertNull(afterCooldown.errorMessage)
    }

    @Test
    fun checkTeamRecruitEligibility_enforcesAgeGapAndStanding() {
        val youngFriendly = NpcStateEntity("world-1", sampleDef.id, 13, NinjaRank.GENIN, friendship = 25)
        // Player age 13 vs NPC age 13 -> eligible
        assertNull(NpcEngine.checkTeamRecruitEligibility(13, sampleDef, youngFriendly))
        // Player age 20 vs NPC age 13 -> age gap 7 > 3 -> rejected
        assertNotNull(NpcEngine.checkTeamRecruitEligibility(20, sampleDef, youngFriendly))
        // Player age 13 vs NPC age 13 with low friendship/trust -> rejected
        val stranger = NpcStateEntity("world-1", sampleDef.id, 13, NinjaRank.GENIN, friendship = 5, trust = 5)
        assertNotNull(NpcEngine.checkTeamRecruitEligibility(13, sampleDef, stranger))

        // Jonin Sensei may be older than the player, but requires Respect/Trust 25+
        val senseiDef = sampleDef.copy(id = "npc_sensei", name = "Sensei Kaito", startingAge = 29, startingRank = NinjaRank.JONIN, isJoninSensei = true, isTeamEligible = false)
        val senseiLowRespect = NpcStateEntity("world-1", senseiDef.id, 29, NinjaRank.JONIN, respect = 10, trust = 10)
        assertNotNull(NpcEngine.checkTeamRecruitEligibility(13, senseiDef, senseiLowRespect))
        val senseiEarned = senseiLowRespect.copy(respect = 25)
        assertNull(NpcEngine.checkTeamRecruitEligibility(13, senseiDef, senseiEarned))
    }

    @Test
    fun simulateNpcAging_advancesAgeAndPromotesEligibleNpcs() {
        val genin = NpcStateEntity("world-1", sampleDef.id, 15, NinjaRank.GENIN)
        val aged = NpcEngine.simulateNpcAging(genin, 1)
        assertEquals(16, aged.ageYears)
        assertEquals(NinjaRank.CHUNIN, aged.rank)
    }
}
