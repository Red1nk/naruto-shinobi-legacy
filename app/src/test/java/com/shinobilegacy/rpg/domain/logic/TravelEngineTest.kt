package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.domain.model.ExplorationEventType
import com.shinobilegacy.rpg.domain.model.LocationType
import com.shinobilegacy.rpg.domain.model.TravelWeather
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TravelEngineTest {

    private val konoha = WorldLocationDefinition(
        id = "konohagakure",
        name = "Hidden Leaf Village",
        nation = "Land of Fire",
        type = LocationType.HIDDEN_VILLAGE,
        mapX = 0.50f,
        mapY = 0.52f,
        dangerRating = 1,
        isSecret = false,
        connectedIds = listOf("fire_forest_death", "uzushio_ruins"),
        leadership = "Hokage",
        securityLevel = "High",
        politicalStance = "Peace",
        facilities = listOf("Clinic"),
        description = "Leaf"
    )

    private val uzushio = WorldLocationDefinition(
        id = "uzushio_ruins",
        name = "Ruins of Uzushiogakure",
        nation = "Land of Water",
        type = LocationType.RUINS,
        mapX = 0.72f,
        mapY = 0.64f,
        dangerRating = 4,
        isSecret = true,
        connectedIds = listOf("konohagakure"),
        leadership = "None",
        securityLevel = "Traps",
        politicalStance = "Forgotten",
        facilities = listOf("Vaults"),
        description = "Ruins"
    )

    @Test
    fun calculateTravelPreview_increasesDaysAndRiskForStormsAndRogueStatus() {
        val clearLoyal = TravelEngine.calculateTravelPreview(konoha, uzushio, TravelWeather.CLEAR, isRogue = false, wantedLevel = 0)
        val stormRogue = TravelEngine.calculateTravelPreview(konoha, uzushio, TravelWeather.HEAVY_RAIN, isRogue = true, wantedLevel = 2)

        assertTrue(stormRogue.estimatedDays > clearLoyal.estimatedDays)
        assertTrue(stormRogue.staminaCost > clearLoyal.staminaCost)
        assertTrue(stormRogue.encounterRiskPercent > clearLoyal.encounterRiskPercent)
    }

    @Test
    fun resolveExploration_canDiscoverSecretNeighborLocation() {
        var discovered: WorldLocationDefinition? = null
        var eventType: ExplorationEventType? = null
        for (seed in 1..20) {
            val (outcome, found) = TravelEngine.resolveExploration(
                currentLocation = konoha,
                undiscoveredNeighbors = listOf(uzushio),
                weather = TravelWeather.CLEAR,
                perception = 25,
                isRogue = false,
                random = Random(seed)
            )
            if (found != null) {
                discovered = found
                eventType = outcome.eventType
                break
            }
        }
        assertNotNull("Expected exploration to discover secret neighbor", discovered)
        assertEquals("uzushio_ruins", discovered?.id)
        assertEquals(ExplorationEventType.SECRET_LOCATION_FOUND, eventType)
    }
}
