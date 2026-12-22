package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.SuccessorMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyEngineTest {

    private val fallenUchiha = DeathRecordEntity(
        recordId = "d-1",
        worldStateId = "world-1",
        characterId = "char-1",
        fullName = "Ren Uchiha",
        ageAtDeath = 29,
        clanName = "Uchiha Clan",
        villageName = "Hidden Leaf Village",
        rankAtDeath = NinjaRank.JONIN,
        causeOfDeath = "Killed in combat",
        accomplishmentsSummary = "Jonin",
        legacyNote = "Remembered",
        inGameDateOfDeath = "Year 119, Month 8, Day 12 (Summer)",
        recordedAtEpochMs = 1L
    )

    @Test
    fun biologicalChild_inheritsPartialRyoAndDormantBloodlineOnly() {
        val bundle = LegacyEngine.computeSuccessorInheritance(
            predecessor = fallenUchiha,
            predecessorRyo = 10_000L,
            predecessorReputation = 80,
            predecessorClanId = "uchiha",
            predecessorBloodlineId = "sharingan",
            mode = SuccessorMode.BIOLOGICAL_CHILD,
            successorName = "Kaito Uchiha"
        )
        assertEquals(1_500L, bundle.inheritedRyo)
        assertEquals(20, bundle.inheritedReputation)
        assertEquals("uchiha", bundle.inheritedClanId)
        assertEquals(BloodlineStatus.DORMANT, bundle.inheritedBloodlineStatus)
        assertTrue(bundle.legacyChronicleNote.contains("Ren Uchiha"))
    }

    @Test
    fun newInSameWorld_startsCleanWithoutInheritedClanOrBloodline() {
        val bundle = LegacyEngine.computeSuccessorInheritance(
            predecessor = fallenUchiha,
            predecessorRyo = 5_000L,
            predecessorReputation = 60,
            predecessorClanId = "uchiha",
            predecessorBloodlineId = "sharingan",
            mode = SuccessorMode.NEW_IN_SAME_WORLD,
            successorName = "Taro"
        )
        assertEquals(250L, bundle.inheritedRyo)
        assertEquals(0, bundle.inheritedReputation)
        assertEquals("clanless", bundle.inheritedClanId)
        assertNull(bundle.inheritedBloodlineId)
        assertEquals(BloodlineStatus.NONE, bundle.inheritedBloodlineStatus)
    }
}
