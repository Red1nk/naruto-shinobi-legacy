package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.CraftingRecipeDefinition
import com.shinobilegacy.rpg.domain.model.EquipmentBonusSummary
import com.shinobilegacy.rpg.domain.model.ItemDefinition
import com.shinobilegacy.rpg.domain.model.ShopType

object EconomyEngine {

    /**
     * Strict 45% resale value prevents buy-sell or craft-sell infinite currency exploits.
     */
    fun sellPriceOf(item: ItemDefinition): Long = (item.buyPrice * 45L) / 100L

    fun isShopAccessible(
        shopType: ShopType,
        isRogue: Boolean,
        currentLocationId: String,
        villageReputation: Int
    ): String? {
        return when (shopType) {
            ShopType.BLACK_MARKET -> {
                val atUnderground = currentLocationId in setOf("rogue_whisper_cavern", "otogakure", "wind_crimson_oasis")
                if (!isRogue && !atUnderground) {
                    "Black Market requires Rogue Ninja status or visiting a covert hideout/oasis."
                } else null
            }
            ShopType.SPECIALTY_MERCHANT -> {
                if (isRogue && currentLocationId !in setOf("rogue_whisper_cavern", "otogakure")) {
                    "Village specialty merchants refuse service to Wanted Rogue Ninja."
                } else if (!isRogue && villageReputation < -20) {
                    "Specialty merchants require Village Reputation -20 or higher."
                } else null
            }
            else -> {
                if (isRogue && currentLocationId !in setOf("rogue_whisper_cavern", "otogakure", "wind_crimson_oasis")) {
                    "Village shops are off-limits to Wanted Rogue Ninja. Visit an oasis or hideout."
                } else null
            }
        }
    }

    fun computeEquipmentBonuses(equippedItems: List<ItemDefinition>): EquipmentBonusSummary {
        return EquipmentBonusSummary(
            attackBonus = equippedItems.sumOf { it.attackBonus },
            defenseBonus = equippedItems.sumOf { it.defenseBonus },
            speedBonus = equippedItems.sumOf { it.speedBonus },
            chakraBonus = equippedItems.sumOf { it.chakraBonus }
        )
    }

    fun checkCraftEligibility(
        recipe: CraftingRecipeDefinition,
        ownedQuantities: Map<String, Int>,
        progression: CharacterProgressionEntity
    ): List<String> {
        val unmet = mutableListOf<String>()
        val statVal = when (recipe.requiredStatName) {
            "medicalNinjutsu" -> progression.medicalNinjutsu
            "chakraControl" -> progression.chakraControl
            "dexterity" -> progression.dexterity
            "fuinjutsu" -> progression.fuinjutsu
            else -> 0
        }
        if (statVal < recipe.requiredStatValue) {
            unmet += "Requires ${recipe.requiredStatName} ${recipe.requiredStatValue}+ (currently $statVal)"
        }
        recipe.ingredients.forEach { (itemId, needed) ->
            val have = ownedQuantities[itemId] ?: 0
            if (have < needed) {
                unmet += "Need $needed x $itemId (have $have)"
            }
        }
        return unmet
    }
}
