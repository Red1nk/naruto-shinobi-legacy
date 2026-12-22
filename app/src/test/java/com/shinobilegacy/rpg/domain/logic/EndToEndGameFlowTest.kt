package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CombatActionType
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.EquipSlot
import com.shinobilegacy.rpg.domain.model.ItemCategory
import com.shinobilegacy.rpg.domain.model.ItemDefinition
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.ShopType
import com.shinobilegacy.rpg.domain.model.SuccessorMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EndToEndGameFlowTest {

    @Test
    fun fullShinobiLifecycle_fromAcademyToChuninToLethalDeathAndBiologicalSuccessor() {
        // 1. Start as Academy Student Uchiha with Dormant Sharingan
        val academy = CharacterEntity(
            characterId = "c-1", worldStateId = "w-1", firstName = "Ren", surname = "Uchiha",
            clanId = "uchiha", clanName = "Uchiha Clan", bloodlineId = "sharingan",
            bloodlineStatus = BloodlineStatus.DORMANT, villageId = "konohagakure",
            villageName = "Hidden Leaf Village", villageReputation = 15,
            currentLocationId = "konohagakure", currentLocation = "Hidden Leaf Village",
            ageYears = 12, rank = NinjaRank.ACADEMY_STUDENT, level = 1, experience = 0L,
            currentHealth = 100, maxHealth = 100, currentChakra = 85, maxChakra = 85,
            currentStamina = 100, maxStamina = 100, ryo = 300L, isAlive = true, currentActivity = ""
        )
        val prog0 = CharacterProgressionEntity("c-1")

        // 2. Verify Genin -> Chunin -> Jonin -> Kage gates cannot be skipped by level alone
        val chuninBlocked = ProgressionEngine.evaluateRankRoadmap(academy.copy(level = 20), prog0)
            .first { it.targetRank == NinjaRank.CHUNIN }
        assertFalse("High-level Academy Student must not be eligible for Chunin without Genin & missions", chuninBlocked.isEligibleNow)

        // 3. Meet Chunin requirements legitimately
        val geninReady = academy.copy(rank = NinjaRank.GENIN, level = 9, villageReputation = 15)
        val progReady = prog0.copy(completedMissionsCount = 6, primaryElement = ChakraElement.FIRE, affinityDiscovered = true)
        val chuninGate = ProgressionEngine.evaluateRankRoadmap(geninReady, progReady)
            .first { it.targetRank == NinjaRank.CHUNIN }
        assertTrue("Genin with Lv.9, 6 missions, and Rep 15 should be eligible for Chunin", chuninGate.isEligibleNow)

        // 4. Equip weapon + real inventory consumables in Combat
        val tanto = ItemDefinition(
            id = "wpn_shinobi_tanto", name = "Tantō", description = "Blade",
            category = ItemCategory.WEAPON, equipSlot = EquipSlot.WEAPON, shopType = ShopType.WEAPON_SHOP,
            buyPrice = 280L, attackBonus = 8, defenseBonus = 1, speedBonus = 2
        )
        val bonuses = EconomyEngine.computeEquipmentBonuses(listOf(tanto))
        val battle = CombatEngine.startBattle(
            character = geninReady.copy(currentHealth = 4),
            progression = progReady,
            encounter = CombatEngine.defaultEncounters().last(), // Veteran Jonin (lethal)
            equipmentAttackBonus = bonuses.attackBonus,
            equipmentDefenseBonus = bonuses.defenseBonus,
            equipmentSpeedBonus = bonuses.speedBonus,
            initialBandages = 3,
            initialSoldierPills = 2,
            random = Random(7)
        )
        assertEquals(3, battle.playerItems[CombatFieldItem.BANDAGE])
        assertEquals(2, battle.playerItems[CombatFieldItem.SOLDIER_PILL])

        // 5. Lethal combat defeat triggers Permanent Death
        val afterFatal = CombatEngine.executePlayerTurn(battle, CombatActionType.BASIC_ATTACK, enemyJutsuLookup = { null }, random = Random(7))
        assertEquals(CombatOutcomeStatus.DEFEATED_KILLED, afterFatal.status)

        // 6. Biological Child Successor inherits capped resources & dormant lineage only
        val deathRecord = DeathRecordEntity(
            recordId = "dr-1", worldStateId = "w-1", characterId = "c-1",
            fullName = "Ren Uchiha", ageAtDeath = 16, clanName = "Uchiha Clan",
            villageName = "Hidden Leaf Village", rankAtDeath = NinjaRank.GENIN,
            causeOfDeath = "Killed by Veteran Jonin", accomplishmentsSummary = "6 missions",
            legacyNote = "Remembered", inGameDateOfDeath = "Year 106", recordedAtEpochMs = 1L
        )
        val inheritance = LegacyEngine.computeSuccessorInheritance(
            predecessor = deathRecord, predecessorRyo = 4_000L, predecessorReputation = 40,
            predecessorClanId = "uchiha", predecessorBloodlineId = "sharingan",
            mode = SuccessorMode.BIOLOGICAL_CHILD, successorName = "Sora Uchiha"
        )
        assertEquals(BloodlineStatus.DORMANT, inheritance.inheritedBloodlineStatus)
        assertEquals(1_500L, inheritance.inheritedRyo)
        assertEquals(10, inheritance.inheritedReputation)
    }
}
