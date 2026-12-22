package com.shinobilegacy.rpg.data.content

import android.content.Context
import com.shinobilegacy.rpg.domain.model.BackgroundCatalog
import com.shinobilegacy.rpg.domain.model.BackgroundDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineCatalog
import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.ClanCatalog
import com.shinobilegacy.rpg.domain.model.ClanDefinition
import com.shinobilegacy.rpg.domain.model.CraftingRecipeCatalog
import com.shinobilegacy.rpg.domain.model.CraftingRecipeDefinition
import com.shinobilegacy.rpg.domain.model.ItemCatalog
import com.shinobilegacy.rpg.domain.model.ItemDefinition
import com.shinobilegacy.rpg.domain.model.JutsuCatalog
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
import com.shinobilegacy.rpg.domain.model.MentorCatalog
import com.shinobilegacy.rpg.domain.model.MentorDefinition
import com.shinobilegacy.rpg.domain.model.MissionCatalog
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.NpcCatalog
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.OrganizationCatalog
import com.shinobilegacy.rpg.domain.model.OrganizationDefinition
import com.shinobilegacy.rpg.domain.model.WorldEventCatalog
import com.shinobilegacy.rpg.domain.model.WorldEventTemplate
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import com.shinobilegacy.rpg.domain.model.WorldManifest
import com.shinobilegacy.rpg.domain.model.WorldMapCatalog
import kotlinx.serialization.json.Json

class ContentAssetLoader(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private var cachedManifest: WorldManifest? = null
    private var cachedClans: List<ClanDefinition>? = null
    private var cachedBloodlines: List<BloodlineDefinition>? = null
    private var cachedBackgrounds: List<BackgroundDefinition>? = null
    private var cachedMentors: List<MentorDefinition>? = null
    private var cachedJutsu: List<JutsuDefinition>? = null
    private var cachedLocations: List<WorldLocationDefinition>? = null
    private var cachedMissions: List<MissionDefinition>? = null
    private var cachedNpcs: List<NpcDefinition>? = null
    private var cachedOrganizations: List<OrganizationDefinition>? = null
    private var cachedWorldEvents: List<WorldEventTemplate>? = null
    private var cachedItems: List<ItemDefinition>? = null
    private var cachedRecipes: List<CraftingRecipeDefinition>? = null

    fun loadWorldManifest(): WorldManifest {
        cachedManifest?.let { return it }
        return readAsset<WorldManifest>("content/world_manifest.json").also {
            cachedManifest = it
        }
    }

    fun loadClans(): List<ClanDefinition> {
        cachedClans?.let { return it }
        return readAsset<ClanCatalog>("content/clans.json").clans.also {
            cachedClans = it
        }
    }

    fun findClanById(clanId: String): ClanDefinition? = loadClans().firstOrNull { it.id == clanId }

    fun loadBloodlines(): List<BloodlineDefinition> {
        cachedBloodlines?.let { return it }
        return readAsset<BloodlineCatalog>("content/bloodlines.json").bloodlines.also {
            cachedBloodlines = it
        }
    }

    fun findBloodlineById(bloodlineId: String?): BloodlineDefinition? {
        if (bloodlineId.isNullOrBlank()) return null
        return loadBloodlines().firstOrNull { it.id == bloodlineId }
    }

    fun loadBackgrounds(): List<BackgroundDefinition> {
        cachedBackgrounds?.let { return it }
        return readAsset<BackgroundCatalog>("content/backgrounds.json").backgrounds.also {
            cachedBackgrounds = it
        }
    }

    fun findBackgroundById(backgroundId: String): BackgroundDefinition? {
        return loadBackgrounds().firstOrNull { it.id == backgroundId }
    }

    fun loadMentors(): List<MentorDefinition> {
        cachedMentors?.let { return it }
        return readAsset<MentorCatalog>("content/mentors.json").mentors.also {
            cachedMentors = it
        }
    }

    fun findMentorById(mentorId: String?): MentorDefinition? {
        if (mentorId.isNullOrBlank()) return null
        return loadMentors().firstOrNull { it.id == mentorId }
    }

    fun loadJutsu(): List<JutsuDefinition> {
        cachedJutsu?.let { return it }
        return readAsset<JutsuCatalog>("content/jutsu.json").jutsu.also {
            cachedJutsu = it
        }
    }

    fun findJutsuById(jutsuId: String): JutsuDefinition? {
        return loadJutsu().firstOrNull { it.id == jutsuId }
    }

    fun loadWorldLocations(): List<WorldLocationDefinition> {
        cachedLocations?.let { return it }
        return readAsset<WorldMapCatalog>("content/world_map.json").locations.also {
            cachedLocations = it
        }
    }

    fun findLocationById(locationId: String): WorldLocationDefinition? {
        return loadWorldLocations().firstOrNull { it.id == locationId }
    }

    fun loadMissions(): List<MissionDefinition> {
        cachedMissions?.let { return it }
        return readAsset<MissionCatalog>("content/missions.json").missions.also {
            cachedMissions = it
        }
    }

    fun loadNpcs(): List<NpcDefinition> {
        cachedNpcs?.let { return it }
        return readAsset<NpcCatalog>("content/npcs.json").npcs.also {
            cachedNpcs = it
        }
    }

    fun findNpcById(npcId: String): NpcDefinition? = loadNpcs().firstOrNull { it.id == npcId }

    fun loadOrganizations(): List<OrganizationDefinition> {
        cachedOrganizations?.let { return it }
        return readAsset<OrganizationCatalog>("content/organizations.json").organizations.also {
            cachedOrganizations = it
        }
    }

    fun loadWorldEvents(): List<WorldEventTemplate> {
        cachedWorldEvents?.let { return it }
        return readAsset<WorldEventCatalog>("content/world_events.json").events.also {
            cachedWorldEvents = it
        }
    }

    fun loadItems(): List<ItemDefinition> {
        cachedItems?.let { return it }
        return readAsset<ItemCatalog>("content/items.json").items.also {
            cachedItems = it
        }
    }

    fun findItemById(itemId: String): ItemDefinition? = loadItems().firstOrNull { it.id == itemId }

    fun loadRecipes(): List<CraftingRecipeDefinition> {
        cachedRecipes?.let { return it }
        return readAsset<CraftingRecipeCatalog>("content/recipes.json").recipes.also {
            cachedRecipes = it
        }
    }

    private inline fun <reified T> readAsset(path: String): T {
        val raw = context.assets.open(path).bufferedReader().use { it.readText() }
        return json.decodeFromString<T>(raw)
    }
}
