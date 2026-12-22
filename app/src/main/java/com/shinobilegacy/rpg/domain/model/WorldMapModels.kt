package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class LocationType(val displayName: String) {
    HIDDEN_VILLAGE("Hidden Village"),
    SETTLEMENT("Settlement"),
    TRAINING_AREA("Training Area"),
    WILDERNESS("Wilderness"),
    RUINS("Ancient Ruins"),
    HIDEOUT("Secret Hideout")
}

@Serializable
data class WorldLocationDefinition(
    val id: String,
    val name: String,
    val nation: String,
    val type: LocationType,
    val mapX: Float,
    val mapY: Float,
    val dangerRating: Int,
    val isSecret: Boolean,
    val connectedIds: List<String>,
    val leadership: String,
    val securityLevel: String,
    val politicalStance: String,
    val facilities: List<String>,
    val description: String
)

@Serializable
data class WorldMapCatalog(
    val schemaVersion: Int,
    val locations: List<WorldLocationDefinition>
)

enum class TravelWeather(
    val displayName: String,
    val extraDays: Int,
    val extraStamina: Int,
    val encounterRiskBonus: Double
) {
    CLEAR("Clear Skies", 0, 0, 0.0),
    HIGH_WINDS("High Winds", 0, 6, 0.04),
    HEAVY_RAIN("Heavy Rain", 1, 10, 0.08),
    DENSE_FOG("Dense Fog", 1, 8, 0.12),
    SANDSTORM("Harsh Storm", 1, 14, 0.10)
}

enum class ExplorationEventType {
    SECRET_LOCATION_FOUND,
    SCROLL_LEAD_XP,
    LOST_RYO_CACHE,
    WANDERING_MERCHANT,
    HOSTILE_AMBUSH,
    HUNTER_NIN_PURSUIT,
    QUIET_SCOUTING
}

data class TravelPreview(
    val destination: WorldLocationDefinition,
    val weather: TravelWeather,
    val estimatedDays: Int,
    val staminaCost: Int,
    val encounterRiskPercent: Int,
    val isDirectRoute: Boolean
)

data class TravelOrExploreOutcome(
    val eventType: ExplorationEventType,
    val daysElapsed: Int,
    val weather: TravelWeather,
    val xpGained: Long,
    val ryoDelta: Long,
    val healthDelta: Int,
    val discoveredLocationName: String?,
    val narrative: String
)
