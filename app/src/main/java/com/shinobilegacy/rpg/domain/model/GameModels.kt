package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class NinjaRank(val displayName: String, val tier: Int) {
    ACADEMY_STUDENT("Academy Student", 0),
    GENIN("Genin", 1),
    CHUNIN("Chunin", 2),
    SPECIAL_JONIN("Special Jonin", 3),
    JONIN("Jonin", 4),
    ANBU("ANBU", 5),
    ELITE_JONIN("Elite Jonin", 6),
    KAGE("Kage", 7)
}

@Serializable
enum class SaveSlotStatus(val displayName: String) {
    ACTIVE("Active"),
    DECEASED("Deceased"),
    RETIRED("Retired")
}

@Serializable
enum class Season(val displayName: String) {
    SPRING("Spring"),
    SUMMER("Summer"),
    AUTUMN("Autumn"),
    WINTER("Winter");

    companion object {
        fun fromMonth(month: Int): Season = when (month) {
            in 3..5 -> SPRING
            in 6..8 -> SUMMER
            in 9..11 -> AUTUMN
            else -> WINTER
        }
    }
}

@Serializable
enum class JournalCategory(val displayName: String) {
    CHRONICLE("Chronicle"),
    MISSION("Mission"),
    RELATIONSHIP("Relationship"),
    DISCOVERY("Discovery"),
    WORLD_EVENT("World Event"),
    LEGACY("Legacy")
}

@Serializable
enum class BloodlineStatus(val displayName: String) {
    NONE("None"),
    DORMANT("Dormant"),
    LATENT("Latent"),
    AWAKENED("Awakened"),
    MASTERED("Mastered")
}

@Serializable
data class StartingVillageOption(
    val id: String,
    val name: String,
    val nation: String,
    val startingLocation: String,
    val summary: String
)

@Serializable
data class WorldManifest(
    val schemaVersion: Int,
    val timelineName: String,
    val startingYear: Int,
    val startingVillages: List<StartingVillageOption>
)

@Serializable
data class AdvancedBloodlineEvolution(
    val name: String,
    val requirements: String
)

@Serializable
data class BloodlineDefinition(
    val id: String,
    val name: String,
    val clanId: String,
    val category: String,
    val startingState: BloodlineStatus,
    val description: String,
    val awakeningRequirements: String,
    val advancedEvolution: AdvancedBloodlineEvolution
)

@Serializable
data class BloodlineCatalog(
    val schemaVersion: Int,
    val bloodlines: List<BloodlineDefinition>
)

@Serializable
data class BackgroundDefinition(
    val id: String,
    val name: String,
    val summary: String,
    val familyHistoryTemplate: String,
    val startingRyoModifier: Int,
    val reputationModifier: Int,
    val healthModifier: Int,
    val chakraModifier: Int,
    val staminaModifier: Int,
    val relationshipTendency: String,
    val narrativeHook: String
)

@Serializable
data class BackgroundCatalog(
    val schemaVersion: Int,
    val backgrounds: List<BackgroundDefinition>
)

@Serializable
data class ClanDefinition(
    val id: String,
    val name: String,
    val defaultSurname: String,
    val nativeVillageId: String? = null,
    val isEstablished: Boolean,
    val bloodlineId: String? = null,
    val history: String,
    val culture: String,
    val familyTraditions: String,
    val startingAdvantages: String,
    val specialAbilities: String,
    val clanTechniques: List<String>,
    val uniqueProgressionPaths: String,
    val potentialMentors: List<String>,
    val clanRelationships: String,
    val specialStoryOpportunities: String,
    val healthBonus: Int = 0,
    val chakraBonus: Int = 0,
    val staminaBonus: Int = 0,
    val startingRyoBonus: Int = 0
)

@Serializable
data class ClanCatalog(
    val schemaVersion: Int,
    val clans: List<ClanDefinition>
)

enum class CustomClanFocus(
    val label: String,
    val summary: String,
    val healthBonus: Int,
    val chakraBonus: Int,
    val staminaBonus: Int
) {
    BALANCED("Balanced Shinobi Discipline", "+5 Health, +5 Stamina", 5, 0, 5),
    CHAKRA_ARTS("Chakra & Sealing Tradition", "+5 Chakra, +5 Stamina", 0, 5, 5),
    MARTIAL_VANGUARD("Taijutsu & Weapon Craft", "+5 Health, +5 Chakra", 5, 5, 0)
}

data class CharacterCreationRequest(
    val firstName: String,
    val surname: String,
    val gender: String,
    val ageYears: Int,
    val appearanceDescription: String,
    val personality: String,
    val birthplace: String,
    val village: StartingVillageOption,
    val clan: ClanDefinition?,
    val isCustomClan: Boolean,
    val customClanName: String,
    val customClanTradition: String,
    val customClanFocus: CustomClanFocus,
    val customClanDormantBloodline: Boolean,
    val background: BackgroundDefinition,
    val familyHistory: String
)

data class WorldCalendar(
    val year: Int,
    val month: Int,
    val day: Int,
    val season: Season
) {
    fun formatted(): String = "Year $year, Month $month, Day $day (${season.displayName})"
}

data class SaveSlotSummary(
    val slotId: String,
    val slotName: String,
    val worldStateId: String,
    val characterId: String,
    val characterFullName: String,
    val clanName: String,
    val villageName: String,
    val rank: NinjaRank,
    val level: Int,
    val ageYears: Int,
    val inGameDate: String,
    val status: SaveSlotStatus,
    val deathSealed: Boolean,
    val lastSavedAtEpochMs: Long
)

data class ActiveSessionState(
    val slotId: String,
    val worldStateId: String,
    val worldSeed: Long,
    val timelineName: String,
    val calendar: WorldCalendar,
    val generationNumber: Int,
    val characterId: String,
    val firstName: String,
    val surname: String,
    val gender: String,
    val appearanceDescription: String,
    val personality: String,
    val birthplace: String,
    val clanId: String,
    val clanName: String,
    val isCustomClan: Boolean,
    val customClanTradition: String,
    val backgroundId: String,
    val backgroundName: String,
    val familyHistory: String,
    val bloodlineId: String?,
    val bloodlineStatus: BloodlineStatus,
    val villageId: String,
    val villageName: String,
    val villageReputation: Int,
    val currentLocationId: String,
    val currentLocation: String,
    val isRogue: Boolean,
    val bountyRyo: Long,
    val wantedLevel: Int,
    val ageYears: Int,
    val rank: NinjaRank,
    val level: Int,
    val experience: Long,
    val currentHealth: Int,
    val maxHealth: Int,
    val currentChakra: Int,
    val maxChakra: Int,
    val currentStamina: Int,
    val maxStamina: Int,
    val ryo: Long,
    val isAlive: Boolean,
    val currentActivity: String,
    val lastSavedAtEpochMs: Long
) {
    val fullName: String get() = "$firstName $surname".trim()
}
