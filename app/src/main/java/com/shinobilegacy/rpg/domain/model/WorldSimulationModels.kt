package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WorldEventCategory(val displayName: String) {
    POLITICAL_TENSION("Political Tension"),
    BORDER_CONFLICT("Border Conflict"),
    DISAPPEARANCE("Ninja Disappearance"),
    VILLAGE_ATTACK("Village Attack"),
    LEADERSHIP_CHANGE("Leadership Change"),
    CLAN_DISPUTE("Clan Dispute"),
    NATURAL_DISASTER("Natural Disaster"),
    WAR("War Mobilization"),
    ALLIANCE("Diplomatic Alliance"),
    ORGANIZATION_ACTIVITY("Organization Activity")
}

@Serializable
data class OrganizationDefinition(
    val id: String,
    val name: String,
    val category: String,
    val requiresRogue: Boolean,
    val minRank: NinjaRank,
    val minLevel: Int,
    val minReputation: Int,
    val requiredStatName: String,
    val requiredStatValue: Int,
    val perkSummary: String,
    val consequences: String,
    val description: String
)

@Serializable
data class OrganizationCatalog(
    val schemaVersion: Int,
    val organizations: List<OrganizationDefinition>
)

@Serializable
data class WorldEventTemplate(
    val id: String,
    val title: String,
    val category: WorldEventCategory,
    val affectedVillageId: String,
    val description: String,
    val tensionDelta: Int,
    val militaryDelta: Int,
    val resourcesDelta: Int,
    val securityDelta: Int,
    val minTension: Int,
    val cooldownDays: Int
)

@Serializable
data class WorldEventCatalog(
    val schemaVersion: Int,
    val events: List<WorldEventTemplate>
)
