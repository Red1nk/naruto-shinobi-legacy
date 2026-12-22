package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class JutsuCategory(val displayName: String) {
    NINJUTSU("Ninjutsu"),
    TAIJUTSU("Taijutsu"),
    GENJUTSU("Genjutsu"),
    DOJUTSU("Dojutsu"),
    MEDICAL_NINJUTSU("Medical Ninjutsu"),
    FUINJUTSU("Fūinjutsu"),
    SUMMONING("Summoning"),
    CLAN("Clan Technique"),
    FORBIDDEN("Forbidden Kinjutsu"),
    WEAPON("Weapon Technique")
}

@Serializable
enum class JutsuRank(val displayName: String) {
    E("E-Rank"),
    D("D-Rank"),
    C("C-Rank"),
    B("B-Rank"),
    A("A-Rank"),
    S("S-Rank")
}

@Serializable
enum class JutsuEffectType {
    DAMAGE,
    HEAL,
    STUN_GENJUTSU,
    DEFENSE_BUFF,
    EVASION_BUFF,
    SEAL_CHAKRA
}

@Serializable
enum class JutsuRange(val displayName: String) {
    CLOSE("Close"),
    MID("Mid"),
    LONG("Long"),
    SELF("Self")
}

@Serializable
data class JutsuDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: JutsuCategory,
    val rank: JutsuRank,
    val chakraCost: Int,
    val staminaCost: Int,
    val basePower: Int,
    val effectType: JutsuEffectType,
    val range: JutsuRange,
    val minLevel: Int,
    val requiredStatName: String,
    val requiredStatValue: Int,
    val requiredClanId: String? = null,
    val requiredBloodlineId: String? = null,
    val requiredElement: ChakraElement? = null,
    val learningMethod: String,
    val cooldownTurns: Int,
    val limitations: String,
    val trainingDaysToLearn: Int = 2,
    val ryoCostToLearn: Int = 0
)

@Serializable
data class JutsuCatalog(
    val schemaVersion: Int,
    val jutsu: List<JutsuDefinition>
)

enum class CombatTerrain(
    val displayName: String,
    val tacticalNote: String,
    val boostedElement: ChakraElement?,
    val dodgeBonusPercent: Int
) {
    TRAINING_GROUND("Village Training Ground", "Balanced open field with wooden posts.", null, 0),
    FOREST_CANOPY("Dense Forest Canopy", "High branches aid stealth, ambush, and evasion (+8% Dodge).", ChakraElement.WIND, 8),
    NARROW_CANYON("Narrow Stone Canyon", "Tight rock walls restrict dodging (-6% Dodge) and boost Earth.", ChakraElement.EARTH, -6),
    MIST_RIVER("Mist-Shrouded Riverbank", "Deep water amplifies Water Release (+15%) and dampens Fire.", ChakraElement.WATER, 4),
    SCORCHED_RIDGE("Sun-Baked Mountain Ridge", "Dry high ground favors Fire and Lightning strikes.", ChakraElement.FIRE, 0)
}

enum class EnemyAiArchetype {
    BALANCED_SPARRER,
    AGGRESSIVE_STRIKER,
    ELEMENTAL_TACTICIAN,
    GENJUTSU_SPECIALIST,
    ELITE_JONIN
}

data class CombatEncounterPreset(
    val id: String,
    val title: String,
    val enemyName: String,
    val enemyRank: NinjaRank,
    val enemyLevel: Int,
    val isLethal: Boolean,
    val terrain: CombatTerrain,
    val archetype: EnemyAiArchetype,
    val element: ChakraElement,
    val maxHealth: Int,
    val maxChakra: Int,
    val maxStamina: Int,
    val attackStat: Int,
    val speedStat: Int,
    val defenseStat: Int,
    val intelligenceStat: Int,
    val xpReward: Long,
    val ryoReward: Long,
    val enemyJutsuIds: List<String>,
    val description: String
)

enum class CombatActionType(val label: String) {
    BASIC_ATTACK("Basic Attack"),
    TAIJUTSU("Taijutsu"),
    NINJUTSU("Ninjutsu"),
    GENJUTSU("Genjutsu"),
    DEFEND("Defend"),
    DODGE("Dodge"),
    COUNTER("Counter"),
    USE_ITEM("Use Item"),
    SUBSTITUTE("Substitute"),
    ESCAPE("Escape")
}

enum class CombatFieldItem(
    val displayName: String,
    val description: String,
    val hpRestore: Int,
    val chakraRestore: Int,
    val staminaRestore: Int
) {
    BANDAGE("Field Bandage", "Restores +30 Health.", 30, 0, 0),
    SOLDIER_PILL("Military Ration Pill", "Restores +35 Chakra and +35 Stamina.", 0, 35, 35)
}

enum class CombatOutcomeStatus {
    ONGOING,
    VICTORY,
    ESCAPED,
    DEFEATED_SPARRING,
    DEFEATED_KILLED
}

data class CombatantState(
    val name: String,
    val rank: NinjaRank,
    val level: Int,
    val element: ChakraElement?,
    val currentHealth: Int,
    val maxHealth: Int,
    val currentChakra: Int,
    val maxChakra: Int,
    val currentStamina: Int,
    val maxStamina: Int,
    val attackPower: Int,
    val speed: Int,
    val defense: Int,
    val intelligence: Int,
    val perception: Int,
    val isDefending: Boolean = false,
    val isDodging: Boolean = false,
    val isCountering: Boolean = false,
    val isSubstituted: Boolean = false,
    val isStunned: Boolean = false,
    val defenseBuffTurns: Int = 0,
    val evasionBuffTurns: Int = 0,
    val cooldowns: Map<String, Int> = emptyMap()
) {
    val isChakraExhausted: Boolean get() = currentChakra <= 0
    val isStaminaExhausted: Boolean get() = currentStamina <= 0
}

data class CombatBattleState(
    val encounter: CombatEncounterPreset,
    val turnNumber: Int,
    val player: CombatantState,
    val enemy: CombatantState,
    val playerItems: Map<CombatFieldItem, Int>,
    val logEntries: List<String>,
    val status: CombatOutcomeStatus = CombatOutcomeStatus.ONGOING
)
