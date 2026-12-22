package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class NpcMemoryType(val displayName: String) {
    KINDNESS("Kindness"),
    INSULT("Insult"),
    SHARED_MISSION("Shared Mission"),
    SPARRED("Sparred Together"),
    SAVED_LIFE("Saved Life"),
    PROMISE("Promise Kept"),
    RIVALRY("Rivalry Declared"),
    BETRAYAL("Betrayal")
}

enum class NpcInteractionType(
    val label: String,
    val description: String,
    val memoryType: NpcMemoryType
) {
    TALK_KINDLY("Share Meal / Talk", "Build Friendship and Trust through genuine conversation.", NpcMemoryType.KINDNESS),
    RESPECTFUL_SPAR("Friendly Spar", "Test skills together to build Respect and Rivalry (+XP).", NpcMemoryType.SPARRED),
    DECLARE_RIVALRY("Declare Rivalry", "Spark a fierce competitive drive (+Rivalry, +Respect).", NpcMemoryType.RIVALRY),
    DEEPEN_BOND("Share Personal Promise", "Deepen Trust and Romantic interest (requires Friendship 35+).", NpcMemoryType.PROMISE),
    PROVOKE("Provoke / Insult", "Antagonize them—permanently recorded in their memory (+Hostility).", NpcMemoryType.INSULT)
}

@Serializable
data class NpcDefinition(
    val id: String,
    val name: String,
    val startingAge: Int,
    val villageId: String,
    val clanName: String,
    val startingRank: NinjaRank,
    val personality: String,
    val background: String,
    val skills: List<String>,
    val goals: String,
    val fears: String,
    val currentLocationName: String,
    val isJoninSensei: Boolean,
    val isTeamEligible: Boolean,
    val greetingNeutral: String,
    val greetingFriendly: String,
    val greetingHostile: String
)

@Serializable
data class NpcCatalog(
    val schemaVersion: Int,
    val npcs: List<NpcDefinition>
)

data class NpcInteractionOutcome(
    val npcName: String,
    val summary: String,
    val xpGained: Long
)
