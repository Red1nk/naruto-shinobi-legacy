package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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

        val (afterInsult, _, _) = NpcEngine.applyInteraction(sampleDef, state0, NpcInteractionType.PROVOKE)
        assertTrue(afterInsult.hostility >= 24)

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
    fun simulateNpcAging_advancesAgeAndPromotesEligibleNpcs() {
        val genin = NpcStateEntity("world-1", sampleDef.id, 15, NinjaRank.GENIN)
        val aged = NpcEngine.simulateNpcAging(genin, 1)
        assertEquals(16, aged.ageYears)
        assertEquals(NinjaRank.CHUNIN, aged.rank)
    }
}
