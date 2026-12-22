package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.domain.model.ExplorationEventType
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.TravelOrExploreOutcome
import com.shinobilegacy.rpg.domain.model.TravelPreview
import com.shinobilegacy.rpg.domain.model.TravelWeather
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

object TravelEngine {

    fun rollWeather(season: Season, nation: String, random: Random = Random.Default): TravelWeather {
        val roll = random.nextDouble()
        return when {
            nation == "Land of Rain" && roll < 0.65 -> TravelWeather.HEAVY_RAIN
            nation == "Land of Water" && roll < 0.55 -> TravelWeather.DENSE_FOG
            nation == "Land of Wind" && roll < 0.45 -> TravelWeather.SANDSTORM
            season == Season.WINTER && roll < 0.40 -> TravelWeather.HIGH_WINDS
            roll < 0.55 -> TravelWeather.CLEAR
            roll < 0.75 -> TravelWeather.HIGH_WINDS
            roll < 0.90 -> TravelWeather.HEAVY_RAIN
            else -> TravelWeather.DENSE_FOG
        }
    }

    fun calculateTravelPreview(
        from: WorldLocationDefinition,
        to: WorldLocationDefinition,
        weather: TravelWeather,
        isRogue: Boolean,
        wantedLevel: Int
    ): TravelPreview {
        val isDirect = to.id in from.connectedIds
        val dist = hypot((to.mapX - from.mapX).toDouble(), (to.mapY - from.mapY).toDouble())
        val baseDays = (dist * 10.0).roundToInt().coerceIn(1, 5) + if (isDirect) 0 else 1
        val totalDays = baseDays + weather.extraDays
        val staminaCost = (totalDays * 12 + weather.extraStamina + to.dangerRating * 3).coerceIn(10, 65)
        val rogueBonus = if (isRogue) 0.12 + wantedLevel * 0.04 else 0.0
        val risk = (0.08 + (to.dangerRating * 0.07) + weather.encounterRiskBonus + rogueBonus).coerceIn(0.05, 0.80)
        return TravelPreview(
            destination = to,
            weather = weather,
            estimatedDays = totalDays,
            staminaCost = staminaCost,
            encounterRiskPercent = (risk * 100).roundToInt(),
            isDirectRoute = isDirect
        )
    }

    fun resolveTravelEvent(
        preview: TravelPreview,
        isRogue: Boolean,
        wantedLevel: Int,
        playerSpeed: Int,
        random: Random = Random.Default
    ): TravelOrExploreOutcome {
        val roll = random.nextDouble()
        val risk = preview.encounterRiskPercent / 100.0

        if (isRogue && roll < (0.14 + wantedLevel * 0.04)) {
            val escaped = playerSpeed >= 18 && random.nextDouble() < 0.55
            val hpLoss = if (escaped) -6 else -18
            return TravelOrExploreOutcome(
                eventType = ExplorationEventType.HUNTER_NIN_PURSUIT,
                daysElapsed = preview.estimatedDays,
                weather = preview.weather,
                xpGained = 55L,
                ryoDelta = 0L,
                healthDelta = hpLoss,
                discoveredLocationName = null,
                narrative = if (escaped) {
                    "Hunter-nin intercepted your trail through ${preview.weather.displayName}, but your speed let you slip past with minor scrapes (-6 HP, +55 XP)."
                } else {
                    "A Hunter-nin squad ambushed you along the road to ${preview.destination.name}! You fought free battered and bleeding (-18 HP, +55 XP)."
                }
            )
        }

        if (roll < risk) {
            val subRoll = random.nextDouble()
            return when {
                subRoll < 0.45 -> TravelOrExploreOutcome(
                    eventType = ExplorationEventType.HOSTILE_AMBUSH,
                    daysElapsed = preview.estimatedDays,
                    weather = preview.weather,
                    xpGained = 45L,
                    ryoDelta = 35L,
                    healthDelta = -(8 + preview.destination.dangerRating * 3),
                    discoveredLocationName = null,
                    narrative = "Rogue bandits sprang an ambush en route to ${preview.destination.name}! You drove them off (+45 XP, +35 Ryō) while taking scrapes."
                )
                subRoll < 0.75 -> TravelOrExploreOutcome(
                    eventType = ExplorationEventType.WANDERING_MERCHANT,
                    daysElapsed = preview.estimatedDays,
                    weather = preview.weather,
                    xpGained = 20L,
                    ryoDelta = 40L,
                    healthDelta = 0,
                    discoveredLocationName = null,
                    narrative = "You escorted a nervous caravan merchant safely into ${preview.destination.name} (+40 Ryō, +20 XP)."
                )
                else -> TravelOrExploreOutcome(
                    eventType = ExplorationEventType.SCROLL_LEAD_XP,
                    daysElapsed = preview.estimatedDays,
                    weather = preview.weather,
                    xpGained = 40L,
                    ryoDelta = 0L,
                    healthDelta = 0,
                    discoveredLocationName = null,
                    narrative = "You studied weathered trail markers and old shinobi camp notes on the way to ${preview.destination.name} (+40 XP)."
                )
            }
        }

        return TravelOrExploreOutcome(
            eventType = ExplorationEventType.QUIET_SCOUTING,
            daysElapsed = preview.estimatedDays,
            weather = preview.weather,
            xpGained = 15L,
            ryoDelta = 0L,
            healthDelta = 0,
            discoveredLocationName = null,
            narrative = "Arrived at ${preview.destination.name} (${preview.destination.nation}) after ${preview.estimatedDays} day(s) under ${preview.weather.displayName}."
        )
    }

    fun resolveExploration(
        currentLocation: WorldLocationDefinition,
        undiscoveredNeighbors: List<WorldLocationDefinition>,
        weather: TravelWeather,
        perception: Int,
        isRogue: Boolean,
        random: Random = Random.Default
    ): Pair<TravelOrExploreOutcome, WorldLocationDefinition?> {
        val discoveryChance = (0.45 + (perception - 10).coerceAtLeast(0) * 0.02).coerceIn(0.35, 0.85)
        if (undiscoveredNeighbors.isNotEmpty() && random.nextDouble() < discoveryChance) {
            val found = undiscoveredNeighbors.first()
            return TravelOrExploreOutcome(
                eventType = ExplorationEventType.SECRET_LOCATION_FOUND,
                daysElapsed = 1,
                weather = weather,
                xpGained = 50L,
                ryoDelta = 0L,
                healthDelta = 0,
                discoveredLocationName = found.name,
                narrative = "Scouting beyond ${currentLocation.name}, you uncovered a hidden route to ${found.name} (${found.nation})! (+50 XP)"
            ) to found
        }

        val roll = random.nextDouble()
        return when {
            roll < 0.30 -> TravelOrExploreOutcome(
                eventType = ExplorationEventType.LOST_RYO_CACHE,
                daysElapsed = 1,
                weather = weather,
                xpGained = 25L,
                ryoDelta = (30L + currentLocation.dangerRating * 20L),
                healthDelta = 0,
                discoveredLocationName = null,
                narrative = "While exploring ${currentLocation.name}, you uncovered an abandoned shinobi supply cache (+${30 + currentLocation.dangerRating * 20} Ryō, +25 XP)."
            ) to null
            roll < 0.60 -> TravelOrExploreOutcome(
                eventType = ExplorationEventType.SCROLL_LEAD_XP,
                daysElapsed = 1,
                weather = weather,
                xpGained = (35L + currentLocation.dangerRating * 10L),
                ryoDelta = 0L,
                healthDelta = 0,
                discoveredLocationName = null,
                narrative = "You discovered a quiet training clearing near ${currentLocation.name} and practiced terrain footwork (+${35 + currentLocation.dangerRating * 10} XP)."
            ) to null
            roll < 0.82 && currentLocation.dangerRating >= 2 -> TravelOrExploreOutcome(
                eventType = if (isRogue) ExplorationEventType.HUNTER_NIN_PURSUIT else ExplorationEventType.HOSTILE_AMBUSH,
                daysElapsed = 1,
                weather = weather,
                xpGained = 55L,
                ryoDelta = 45L,
                healthDelta = -(6 + currentLocation.dangerRating * 3),
                discoveredLocationName = null,
                narrative = if (isRogue) {
                    "You spotted a Hunter-nin tracker near ${currentLocation.name} and broke contact after a brief clash (+55 XP, +45 Ryō)."
                } else {
                    "You ran into a hostile rogue scout near ${currentLocation.name} and forced them to retreat (+55 XP, +45 Ryō)."
                }
            ) to null
            else -> TravelOrExploreOutcome(
                eventType = ExplorationEventType.QUIET_SCOUTING,
                daysElapsed = 1,
                weather = weather,
                xpGained = 20L,
                ryoDelta = 0L,
                healthDelta = 0,
                discoveredLocationName = null,
                narrative = "You patrolled the perimeter of ${currentLocation.name} under ${weather.displayName}, mapping landmarks (+20 XP)."
            ) to null
        }
    }
}
