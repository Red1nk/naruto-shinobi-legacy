package com.shinobilegacy.rpg.data.content

import com.shinobilegacy.rpg.domain.logic.EconomyEngine
import com.shinobilegacy.rpg.domain.model.BackgroundCatalog
import com.shinobilegacy.rpg.domain.model.BloodlineCatalog
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ClanCatalog
import com.shinobilegacy.rpg.domain.model.CraftingRecipeCatalog
import com.shinobilegacy.rpg.domain.model.ItemCatalog
import com.shinobilegacy.rpg.domain.model.ItemCategory
import com.shinobilegacy.rpg.domain.model.JutsuCatalog
import com.shinobilegacy.rpg.domain.model.JutsuCategory
import com.shinobilegacy.rpg.domain.model.MentorCatalog
import com.shinobilegacy.rpg.domain.model.MissionCatalog
import com.shinobilegacy.rpg.domain.model.MissionCategory
import com.shinobilegacy.rpg.domain.model.NpcCatalog
import com.shinobilegacy.rpg.domain.model.OrganizationCatalog
import com.shinobilegacy.rpg.domain.model.WorldEventCatalog
import com.shinobilegacy.rpg.domain.model.WorldEventCategory
import com.shinobilegacy.rpg.domain.model.WorldManifest
import com.shinobilegacy.rpg.domain.model.WorldMapCatalog
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentDatabaseIntegrityTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun assetFile(name: String): File {
        val direct = File("src/main/assets/content/$name")
        if (direct.exists()) return direct
        return File("app/src/main/assets/content/$name")
    }

    @Test
    fun allAuthoredJsonCatalogs_parseCleanlyAndMeetDesignRules() {
        val manifest = json.decodeFromString<WorldManifest>(assetFile("world_manifest.json").readText())
        val clans = json.decodeFromString<ClanCatalog>(assetFile("clans.json").readText()).clans
        val bloodlines = json.decodeFromString<BloodlineCatalog>(assetFile("bloodlines.json").readText()).bloodlines
        val backgrounds = json.decodeFromString<BackgroundCatalog>(assetFile("backgrounds.json").readText()).backgrounds
        val mentors = json.decodeFromString<MentorCatalog>(assetFile("mentors.json").readText()).mentors
        val jutsu = json.decodeFromString<JutsuCatalog>(assetFile("jutsu.json").readText()).jutsu
        val locations = json.decodeFromString<WorldMapCatalog>(assetFile("world_map.json").readText()).locations
        val missions = json.decodeFromString<MissionCatalog>(assetFile("missions.json").readText()).missions
        val npcs = json.decodeFromString<NpcCatalog>(assetFile("npcs.json").readText()).npcs
        val orgs = json.decodeFromString<OrganizationCatalog>(assetFile("organizations.json").readText()).organizations
        val worldEvents = json.decodeFromString<WorldEventCatalog>(assetFile("world_events.json").readText()).events
        val items = json.decodeFromString<ItemCatalog>(assetFile("items.json").readText()).items
        val recipes = json.decodeFromString<CraftingRecipeCatalog>(assetFile("recipes.json").readText()).recipes

        assertTrue("Expected at least 5 starting villages", manifest.startingVillages.size >= 5)
        assertTrue("Expected at least 26 distinct jutsu after Phase 12 expansion", jutsu.size >= 26)
        assertTrue("Expected at least 30 distinct authored missions across all ranks", missions.size >= 30)
        assertTrue("Every authored mission should include a multi-stage preludeScene with dialogue", missions.all { it.preludeScene != null && it.preludeScene.choices.size >= 2 })
        assertTrue("Expected at least 22 distinct items after Phase 12 expansion", items.size >= 22)
        assertTrue("Expected at least 12 distinct NPCs after Phase 12 expansion", npcs.size >= 12)
        val itemMap = items.associateBy { it.id }
        assertEquals("Item IDs must be unique", items.size, itemMap.size)
        val itemCats = items.map { it.category }.toSet()
        ItemCategory.entries.forEach { cat ->
            assertTrue("Missing item category in items.json: $cat", cat in itemCats)
        }
        // Anti-exploit invariant: crafted output resale value must be < total buy price of ingredients
        recipes.forEach { r ->
            val outItem = itemMap[r.outputItemId]!!
            val resale = EconomyEngine.sellPriceOf(outItem) * r.outputQuantity
            val ingCost = r.ingredients.entries.sumOf { (id, qty) -> itemMap[id]!!.buyPrice * qty }
            assertTrue("Crafting exploit detected in ${r.id}: resale $resale >= cost $ingCost", resale < ingCost)
        }
        assertTrue("Expected at least 6 organizations", orgs.size >= 6)
        val eventCategories = worldEvents.map { it.category }.toSet()
        WorldEventCategory.entries.forEach { cat ->
            assertTrue("Missing world event category in world_events.json: $cat", cat in eventCategories)
        }
        assertEquals("NPC IDs must be unique", npcs.size, npcs.map { it.id }.toSet().size)
        assertTrue("Expected at least 8 authored NPCs", npcs.size >= 8)
        assertEquals("Mission IDs must be unique", missions.size, missions.map { it.id }.toSet().size)
        assertTrue("Expected original 3-chapter main story arc", missions.count { it.category == MissionCategory.MAIN_STORY } >= 3)
        assertTrue("Every mission must have at least 2 branching choices", missions.all { it.choices.size >= 2 })
        val locIds = locations.map { it.id }.toSet()
        assertEquals("World location IDs must be unique", locations.size, locIds.size)
        val nations = locations.map { it.nation }.toSet()
        listOf(
            "Land of Fire", "Land of Wind", "Land of Water", "Land of Lightning",
            "Land of Earth", "Land of Iron", "Land of Rain", "Land of Sound", "Land of Grass"
        ).forEach { nation ->
            assertTrue("Missing nation in world_map.json: $nation", nation in nations)
        }
        locations.forEach { loc ->
            loc.connectedIds.forEach { target ->
                assertTrue("Location ${loc.id} references unknown connectedId: $target", target in locIds)
            }
        }
        assertTrue("Expected mentors for every starting village", manifest.startingVillages.all { v -> mentors.any { it.villageId == v.id } })
        val jutsuCategories = jutsu.map { it.category }.toSet()
        JutsuCategory.entries.forEach { cat ->
            assertTrue("Missing jutsu category in jutsu.json: $cat", cat in jutsuCategories)
        }

        val clanIds = clans.map { it.id }.toSet()
        assertEquals("Clan IDs must be unique", clans.size, clanIds.size)
        val requiredClans = listOf(
            "uchiha", "hyuga", "uzumaki", "senju", "nara",
            "akimichi", "yamanaka", "aburame", "inuzuka",
            "sarutobi", "hatake", "ikari", "clanless"
        )
        requiredClans.forEach { id ->
            assertTrue("Missing required clan: $id", id in clanIds)
        }

        val bloodlineMap = bloodlines.associateBy { it.id }
        assertEquals("Bloodline IDs must be unique", bloodlines.size, bloodlineMap.size)
        bloodlines.forEach { bl ->
            assertNotEquals("Bloodline ${bl.id} must not start AWAKENED", BloodlineStatus.AWAKENED, bl.startingState)
            assertNotEquals("Bloodline ${bl.id} must not start MASTERED", BloodlineStatus.MASTERED, bl.startingState)
        }
        clans.mapNotNull { it.bloodlineId }.forEach { blId ->
            assertTrue("Clan references unknown bloodlineId: $blId", blId in bloodlineMap)
        }

        val backgroundIds = backgrounds.map { it.id }.toSet()
        assertEquals("Background IDs must be unique", backgrounds.size, backgroundIds.size)
        assertEquals("All 8 required backgrounds should be present", 8, backgrounds.size)
    }
}
