package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CombatActionType
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.JutsuCategory
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
import com.shinobilegacy.rpg.domain.model.JutsuEffectType
import com.shinobilegacy.rpg.domain.model.JutsuRange
import com.shinobilegacy.rpg.domain.model.JutsuRank
import com.shinobilegacy.rpg.domain.model.NinjaRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CombatEngineTest {

    private fun academyChar(): CharacterEntity = CharacterEntity(
        characterId = "char-1",
        worldStateId = "world-1",
        firstName = "Ren",
        surname = "Uchiha",
        clanId = "uchiha",
        clanName = "Uchiha Clan",
        bloodlineId = "sharingan",
        bloodlineStatus = BloodlineStatus.DORMANT,
        villageId = "konohagakure",
        villageName = "Hidden Leaf Village",
        currentLocation = "Konoha Academy Courtyard",
        ageYears = 12,
        rank = NinjaRank.ACADEMY_STUDENT,
        level = 1,
        experience = 0L,
        currentHealth = 100,
        maxHealth = 100,
        currentChakra = 85,
        maxChakra = 85,
        currentStamina = 100,
        maxStamina = 100,
        ryo = 200L,
        isAlive = true,
        currentActivity = "Training"
    )

    private val fireball = JutsuDefinition(
        id = "fire_great_fireball",
        name = "Fire Style: Great Fireball Technique",
        description = "Fireball",
        category = JutsuCategory.NINJUTSU,
        rank = JutsuRank.C,
        chakraCost = 24,
        staminaCost = 6,
        basePower = 36,
        effectType = JutsuEffectType.DAMAGE,
        range = JutsuRange.MID,
        minLevel = 3,
        requiredStatName = "ninjutsu",
        requiredStatValue = 16,
        requiredElement = ChakraElement.FIRE,
        learningMethod = "Fire Training",
        cooldownTurns = 2,
        limitations = "Costly",
        trainingDaysToLearn = 3,
        ryoCostToLearn = 120
    )

    private val sharinganJutsu = JutsuDefinition(
        id = "dojutsu_sharingan_read",
        name = "Sharingan: Kinetic Prediction",
        description = "Dojutsu",
        category = JutsuCategory.DOJUTSU,
        rank = JutsuRank.A,
        chakraCost = 28,
        staminaCost = 6,
        basePower = 44,
        effectType = JutsuEffectType.STUN_GENJUTSU,
        range = JutsuRange.MID,
        minLevel = 12,
        requiredStatName = "perception",
        requiredStatValue = 26,
        requiredClanId = "uchiha",
        requiredBloodlineId = "sharingan",
        learningMethod = "Awakened Sharingan",
        cooldownTurns = 3,
        limitations = "Requires awakened Sharingan",
        trainingDaysToLearn = 5,
        ryoCostToLearn = 300
    )

    @Test
    fun checkJutsuLearnEligibility_blocksBeginnersFromHighRankAndUnawakenedDojutsu() {
        val c = academyChar()
        val p = CharacterProgressionEntity(characterId = c.characterId)

        val fireballUnmet = CombatEngine.checkJutsuLearnEligibility(fireball, c, p)
        assertTrue("Beginner should not learn C-rank Fireball immediately", fireballUnmet.isNotEmpty())

        val sharinganUnmet = CombatEngine.checkJutsuLearnEligibility(
            sharinganJutsu,
            c.copy(level = 15, ryo = 500L),
            p.copy(perception = 30)
        )
        assertTrue("Dormant Sharingan must block Dojutsu technique", sharinganUnmet.any { it.contains("AWAKENED") })
    }

    @Test
    fun combatTurn_substituteBlocksIncomingAttackAndItemsRestoreVitals() {
        val c = academyChar()
        val p = CharacterProgressionEntity(characterId = c.characterId, primaryElement = ChakraElement.FIRE)
        val spar = CombatEngine.defaultEncounters().first()
        val battle0 = CombatEngine.startBattle(c, p, spar, random = Random(1))

        val battle1 = CombatEngine.executePlayerTurn(
            state = battle0,
            action = CombatActionType.SUBSTITUTE,
            enemyJutsuLookup = { null },
            random = Random(1)
        )
        assertEquals(2, battle1.turnNumber)
        assertTrue(battle1.player.cooldowns.containsKey("academy_substitution"))
        assertTrue(battle1.logEntries.any { it.contains("Body Replacement") })

        val hurtBattle = battle1.copy(player = battle1.player.copy(currentHealth = 50))
        val afterItem = CombatEngine.executePlayerTurn(
            state = hurtBattle,
            action = CombatActionType.USE_ITEM,
            selectedItem = CombatFieldItem.BANDAGE,
            enemyJutsuLookup = { null },
            random = Random(99)
        )
        assertEquals(1, afterItem.playerItems[CombatFieldItem.BANDAGE])
    }

    @Test
    fun lethalCombatDefeat_triggersPermanentDeathOutcome() {
        val c = academyChar().copy(currentHealth = 5)
        val p = CharacterProgressionEntity(characterId = c.characterId)
        val joninEncounter = CombatEngine.defaultEncounters().last()
        assertTrue(joninEncounter.isLethal)

        val battle0 = CombatEngine.startBattle(c, p, joninEncounter, random = Random(7))
        val afterTurn = CombatEngine.executePlayerTurn(
            state = battle0,
            action = CombatActionType.BASIC_ATTACK,
            enemyJutsuLookup = { fireball },
            random = Random(7)
        )
        assertEquals(CombatOutcomeStatus.DEFEATED_KILLED, afterTurn.status)
    }
}
