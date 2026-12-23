package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.WorldStateEntity
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CoreAttribute
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.TrainingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProgressionEngineTest {

    private fun sampleCharacter(level: Int = 1, xp: Long = 0L): CharacterEntity = CharacterEntity(
        characterId = "char-1",
        worldStateId = "world-1",
        firstName = "Ren",
        surname = "Uchiha",
        clanId = "uchiha",
        clanName = "Uchiha Clan",
        villageId = "konohagakure",
        villageName = "Hidden Leaf Village",
        currentLocation = "Konoha Academy Courtyard",
        ageYears = 12,
        rank = NinjaRank.ACADEMY_STUDENT,
        level = level,
        experience = xp,
        currentHealth = 100,
        maxHealth = 100,
        currentChakra = 85,
        maxChakra = 85,
        currentStamina = 100,
        maxStamina = 100,
        ryo = 300L,
        isAlive = true,
        currentActivity = "Enrolled"
    )

    @Test
    fun elementalWheel_enforcesCanonicalAdvantages() {
        assertEquals(ChakraElement.WIND, ChakraElement.FIRE.strongAgainst())
        assertEquals(ChakraElement.LIGHTNING, ChakraElement.WIND.strongAgainst())
        assertEquals(ChakraElement.EARTH, ChakraElement.LIGHTNING.strongAgainst())
        assertEquals(ChakraElement.WATER, ChakraElement.EARTH.strongAgainst())
        assertEquals(ChakraElement.FIRE, ChakraElement.WATER.strongAgainst())

        assertEquals(1.30f, ChakraElement.FIRE.effectivenessMultiplierAgainst(ChakraElement.WIND), 0.001f)
        assertEquals(0.75f, ChakraElement.FIRE.effectivenessMultiplierAgainst(ChakraElement.WATER), 0.001f)
        assertEquals(1.00f, ChakraElement.FIRE.effectivenessMultiplierAgainst(ChakraElement.EARTH), 0.001f)
    }

    @Test
    fun applyExperience_levelsUpWithoutAutoPromotingRank() {
        val c = sampleCharacter(level = 1, xp = 0L)
        val p = CharacterProgressionEntity(characterId = c.characterId)

        val (updatedChar, updatedProg, levelsGained) = ProgressionEngine.applyExperience(c, p, 500L)
        assertTrue("Expected at least 2 levels gained", levelsGained >= 2)
        assertEquals(NinjaRank.ACADEMY_STUDENT, updatedChar.rank)
        assertEquals(levelsGained * ProgressionEngine.ATTRIBUTE_POINTS_PER_LEVEL, updatedProg.unspentAttributePoints)
    }

    @Test
    fun spendAttributePoint_updatesDerivedVitals() {
        val c = sampleCharacter()
        val p = CharacterProgressionEntity(characterId = c.characterId, unspentAttributePoints = 2)

        val pair = ProgressionEngine.spendAttributePoint(c, p, CoreAttribute.ENDURANCE)
        assertNotNull(pair)
        assertEquals(11, pair!!.second.endurance)
        assertEquals(1, pair.second.unspentAttributePoints)
        assertEquals(106, pair.first.maxHealth)
        assertEquals(104, pair.first.maxStamina)
    }

    @Test
    fun executeTraining_appliesDiminishingReturnsAndAdvancesCalendar() {
        val c = sampleCharacter()
        val p1 = CharacterProgressionEntity(characterId = c.characterId)

        val (c2, p2, out1) = ProgressionEngine.executeTraining(c, p1, TrainingType.NINJUTSU, null, Random(42))
        assertEquals(100, out1.diminishingReturnPercent)
        assertTrue(p2.ninjutsu > p1.ninjutsu)

        val (_, p3, out2) = ProgressionEngine.executeTraining(c2, p2, TrainingType.NINJUTSU, null, Random(42))
        assertEquals(85, out2.diminishingReturnPercent)
        assertEquals(2, p3.consecutiveSameTrainingCount)

        val world = WorldStateEntity(
            worldStateId = "world-1",
            worldSeed = 123L,
            timelineName = "Alternate",
            currentYear = 102,
            currentMonth = 12,
            currentDay = 30,
            season = Season.WINTER,
            generationNumber = 1,
            createdAtEpochMs = 0L
        )
        val (nextWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 2)
        assertEquals(103, nextWorld.currentYear)
        assertEquals(1, nextWorld.currentMonth)
        assertEquals(2, nextWorld.currentDay)
        assertEquals(1, yearsPassed)
    }

    @Test
    fun evaluateRankRoadmap_gatesGeninUntilRequirementsMet() {
        val weakChar = sampleCharacter(level = 1)
        val weakProg = CharacterProgressionEntity(characterId = weakChar.characterId)
        val weakGate = ProgressionEngine.evaluateRankRoadmap(weakChar, weakProg).first()
        assertFalse(weakGate.isEligibleNow)

        val readyChar = sampleCharacter(level = 3)
        val readyProg = CharacterProgressionEntity(
            characterId = readyChar.characterId,
            chakraControl = 15,
            ninjutsu = 15,
            taijutsu = 13,
            totalTrainingSessions = 6
        )
        val readyGate = ProgressionEngine.evaluateRankRoadmap(readyChar, readyProg).first()
        assertTrue(readyGate.isEligibleNow)
    }

    @Test
    fun trainingStatCaps_andIkariClanTraining_enforceBalancedProgression() {
        val academyIkari = sampleCharacter(level = 2).copy(
            clanId = "ikari",
            clanName = "Ikari Clan",
            rank = NinjaRank.ACADEMY_STUDENT
        )
        assertEquals(18, ProgressionEngine.trainingStatCapFor(NinjaRank.ACADEMY_STUDENT, hasMatchingMentor = false))
        assertEquals(22, ProgressionEngine.trainingStatCapFor(NinjaRank.ACADEMY_STUDENT, hasMatchingMentor = true))
        assertEquals(30, ProgressionEngine.trainingStatCapFor(NinjaRank.GENIN, hasMatchingMentor = false))

        // At Academy cap (18), solo clan training should NOT push endurance above 18
        val cappedProg = CharacterProgressionEntity(characterId = academyIkari.characterId, endurance = 18, ninjutsu = 18)
        val (_, afterCapped, _) = ProgressionEngine.executeTraining(academyIkari, cappedProg, TrainingType.CLAN, null, Random(42))
        assertEquals(18, afterCapped.endurance)
        assertEquals(18, afterCapped.ninjutsu)

        // Below cap, Ikari clan training builds Endurance, Ninjutsu, and Max HP and consumes 1 training drill
        val freshProg = CharacterProgressionEntity(characterId = academyIkari.characterId, endurance = 10, ninjutsu = 10, trainingAllowance = 4)
        val (afterChar, afterFresh, _) = ProgressionEngine.executeTraining(academyIkari, freshProg, TrainingType.CLAN, null, Random(42))
        assertTrue(afterFresh.endurance > freshProg.endurance)
        assertTrue(afterChar.maxHealth > academyIkari.maxHealth)
        assertEquals(3, afterFresh.trainingAllowance)
    }
}
