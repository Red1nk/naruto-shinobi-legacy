package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.CraftingRecipeDefinition
import com.shinobilegacy.rpg.domain.model.EquipSlot
import com.shinobilegacy.rpg.domain.model.ItemCategory
import com.shinobilegacy.rpg.domain.model.ItemDefinition
import com.shinobilegacy.rpg.domain.model.ShopType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyEngineTest {

    private val katana = ItemDefinition(
        id = "wpn_chakra_katana",
        name = "Chakra Katana",
        description = "Blade",
        category = ItemCategory.WEAPON,
        equipSlot = EquipSlot.WEAPON,
        shopType = ShopType.SPECIALTY_MERCHANT,
        buyPrice = 780L,
        attackBonus = 15,
        defenseBonus = 2,
        speedBonus = 1,
        chakraBonus = 10
    )

    @Test
    fun sellPriceAndEquipmentBonuses_calculateCleanly() {
        assertEquals(351L, EconomyEngine.sellPriceOf(katana))
        assertTrue("Sell price must be strictly less than buy price", EconomyEngine.sellPriceOf(katana) < katana.buyPrice)

        val bonuses = EconomyEngine.computeEquipmentBonuses(listOf(katana))
        assertEquals(15, bonuses.attackBonus)
        assertEquals(2, bonuses.defenseBonus)
        assertEquals(1, bonuses.speedBonus)
        assertEquals(10, bonuses.chakraBonus)
    }

    @Test
    fun shopAccess_gatesBlackMarketToRogueOrHideout() {
        assertNotNull(EconomyEngine.isShopAccessible(ShopType.BLACK_MARKET, isRogue = false, currentLocationId = "konohagakure", villageReputation = 10))
        assertNull(EconomyEngine.isShopAccessible(ShopType.BLACK_MARKET, isRogue = true, currentLocationId = "rogue_whisper_cavern", villageReputation = -100))
    }

    @Test
    fun checkCraftEligibility_enforcesSkillAndMaterials() {
        val recipe = CraftingRecipeDefinition(
            id = "craft_salve",
            outputItemId = "med_herbal_salve",
            outputQuantity = 1,
            ingredients = mapOf("mat_silver_herb" to 2),
            requiredStatName = "medicalNinjutsu",
            requiredStatValue = 8,
            daysRequired = 1,
            description = "Salve"
        )
        val unmet = EconomyEngine.checkCraftEligibility(
            recipe = recipe,
            ownedQuantities = mapOf("mat_silver_herb" to 1),
            progression = CharacterProgressionEntity("c1", medicalNinjutsu = 5)
        )
        assertEquals(2, unmet.size)
    }
}
