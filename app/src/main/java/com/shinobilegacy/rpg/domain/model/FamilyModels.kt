package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class FamilyRelation(val displayName: String) {
    SPOUSE("Spouse"),
    CHILD("Biological Child"),
    RELATIVE("Clan Relative"),
    ANCESTOR("Honored Ancestor")
}

enum class SuccessorMode(val displayName: String) {
    BIOLOGICAL_CHILD("Continue as Biological Child"),
    CLAN_RELATIVE("Create Clan Relative / Successor"),
    NEW_IN_SAME_WORLD("New Shinobi in Same World")
}

data class LegacyInheritanceBundle(
    val inheritedRyo: Long,
    val inheritedReputation: Int,
    val inheritedClanId: String,
    val inheritedClanName: String,
    val inheritedBloodlineId: String?,
    val inheritedBloodlineStatus: BloodlineStatus,
    val legacyChronicleNote: String
)
