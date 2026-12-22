package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ItemCategory(val displayName: String) {
    WEAPON("Weapons"),
    ARMOR("Armor"),
    NINJA_TOOL("Ninja Tools"),
    CONSUMABLE("Consumables"),
    MEDICAL_SUPPLY("Medical Supplies"),
    SCROLL("Scrolls"),
    JUTSU_MATERIAL("Jutsu Materials"),
    QUEST_ITEM("Quest Items"),
    COLLECTIBLE("Collectibles"),
    SPECIAL_EQUIPMENT("Special Equipment")
}

@Serializable
enum class EquipSlot(val displayName: String) {
    WEAPON("Weapon"),
    ARMOR("Armor"),
    ACCESSORY("Accessory")
}

@Serializable
enum class ShopType(val displayName: String) {
    GENERAL_STORE("General Store"),
    WEAPON_SHOP("Weapon Shop"),
    MEDICAL_STORE("Medical Supply Store"),
    SPECIALTY_MERCHANT("Specialty Merchant"),
    BLACK_MARKET("Black Market")
}

@Serializable
data class ItemDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val equipSlot: EquipSlot? = null,
    val shopType: ShopType? = null,
    val buyPrice: Long,
    val attackBonus: Int = 0,
    val defenseBonus: Int = 0,
    val speedBonus: Int = 0,
    val chakraBonus: Int = 0,
    val hpRestore: Int = 0,
    val chakraRestore: Int = 0,
    val staminaRestore: Int = 0,
    val curesMinorInjury: Boolean = false,
    val minLevel: Int = 1,
    val requiredClanId: String? = null
)

@Serializable
data class ItemCatalog(
    val schemaVersion: Int,
    val items: List<ItemDefinition>
)

@Serializable
data class CraftingRecipeDefinition(
    val id: String,
    val outputItemId: String,
    val outputQuantity: Int,
    val ingredients: Map<String, Int>,
    val requiredStatName: String,
    val requiredStatValue: Int,
    val daysRequired: Int,
    val description: String
)

@Serializable
data class CraftingRecipeCatalog(
    val schemaVersion: Int,
    val recipes: List<CraftingRecipeDefinition>
)

data class EquipmentBonusSummary(
    val attackBonus: Int = 0,
    val defenseBonus: Int = 0,
    val speedBonus: Int = 0,
    val chakraBonus: Int = 0
)
