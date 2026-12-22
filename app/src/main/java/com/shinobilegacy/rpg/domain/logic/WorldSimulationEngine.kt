package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.VillageStateEntity
import com.shinobilegacy.rpg.domain.model.OrganizationDefinition
import com.shinobilegacy.rpg.domain.model.WorldEventTemplate
import kotlin.random.Random

object WorldSimulationEngine {

    fun generateInitialVillageStates(worldStateId: String, worldSeed: Long): List<VillageStateEntity> {
        val rng = Random(worldSeed xor 0x7711L)
        val villages = listOf(
            Triple("konohagakure", "Hidden Leaf Village", "Hokage"),
            Triple("sunagakure", "Hidden Sand Village", "Kazekage"),
            Triple("kirigakure", "Hidden Mist Village", "Mizukage"),
            Triple("kumogakure", "Hidden Cloud Village", "Raikage"),
            Triple("iwagakure", "Hidden Stone Village", "Tsuchikage"),
            Triple("amegakure", "Hidden Rain Village", "Rain Tower Authority")
        )
        return villages.map { (id, name, leader) ->
            val tension = rng.nextInt(15, 45)
            VillageStateEntity(
                worldStateId = worldStateId,
                villageId = id,
                villageName = name,
                leaderTitle = leader,
                politicalTension = tension,
                militaryStrength = rng.nextInt(55, 88),
                resources = rng.nextInt(50, 85),
                securityLevel = rng.nextInt(58, 90),
                allianceStatus = allianceStatusForTension(tension)
            )
        }
    }

    fun allianceStatusForTension(tension: Int): String = when {
        tension >= 75 -> "Open War Alert"
        tension >= 55 -> "Border Skirmishes"
        tension >= 35 -> "Fragile Truce"
        tension >= 18 -> "Cautious Peace"
        else -> "Allied Stability"
    }

    fun selectNextWorldEvent(
        templates: List<WorldEventTemplate>,
        villages: List<VillageStateEntity>,
        recentEventIds: Set<String>,
        worldSeed: Long,
        absoluteDay: Int
    ): WorldEventTemplate? {
        val villageMap = villages.associateBy { it.villageId }
        val eligible = templates.filter { evt ->
            val v = villageMap[evt.affectedVillageId]
            val tensionOk = v == null || v.politicalTension >= evt.minTension
            tensionOk && evt.id !in recentEventIds
        }.ifEmpty { templates }

        val rng = Random(worldSeed xor (absoluteDay.toLong() * 31L))
        return eligible.randomOrNull(rng)
    }

    fun applyEventToVillage(
        village: VillageStateEntity,
        event: WorldEventTemplate
    ): VillageStateEntity {
        val newTension = (village.politicalTension + event.tensionDelta).coerceIn(0, 100)
        return village.copy(
            politicalTension = newTension,
            militaryStrength = (village.militaryStrength + event.militaryDelta).coerceIn(10, 100),
            resources = (village.resources + event.resourcesDelta).coerceIn(10, 100),
            securityLevel = (village.securityLevel + event.securityDelta).coerceIn(10, 100),
            allianceStatus = allianceStatusForTension(newTension)
        )
    }

    fun checkOrganizationEligibility(
        org: OrganizationDefinition,
        character: CharacterEntity,
        progression: CharacterProgressionEntity
    ): List<String> {
        val unmet = mutableListOf<String>()
        if (org.requiresRogue && !character.isRogue) {
            unmet += "Requires Rogue Ninja status"
        }
        if (!org.requiresRogue && character.isRogue) {
            unmet += "Not available to Wanted Rogue Ninja"
        }
        if (character.rank.tier < org.minRank.tier) {
            unmet += "Requires ${org.minRank.displayName} rank+"
        }
        if (character.level < org.minLevel) {
            unmet += "Requires Level ${org.minLevel}+ (currently ${character.level})"
        }
        if (!org.requiresRogue && character.villageReputation < org.minReputation) {
            unmet += "Requires Village Reputation ${org.minReputation}+ (currently ${character.villageReputation})"
        }
        val statVal = when (org.requiredStatName) {
            "speed" -> progression.speed
            "intelligence" -> progression.intelligence
            "perception" -> progression.perception
            "dexterity" -> progression.dexterity
            "ninjutsu" -> progression.ninjutsu
            "medicalNinjutsu" -> progression.medicalNinjutsu
            else -> 0
        }
        if (statVal < org.requiredStatValue) {
            unmet += "Requires ${org.requiredStatName} ${org.requiredStatValue}+ (currently $statVal)"
        }
        return unmet
    }
}
