package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.CharacterCreationRequest

data class ComputedStartingProfile(
    val firstName: String,
    val surname: String,
    val gender: String,
    val ageYears: Int,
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
    val maxHealth: Int,
    val maxChakra: Int,
    val maxStamina: Int,
    val startingRyo: Long,
    val villageReputation: Int,
    val openingChronicleBody: String
)

object CharacterCreationEngine {
    const val BASE_HEALTH = 100
    const val BASE_CHAKRA = 80
    const val BASE_STAMINA = 100
    const val BASE_RYO = 250L
    const val MIN_STARTING_RYO = 50L

    fun validate(request: CharacterCreationRequest): String? {
        if (request.firstName.trim().isBlank()) {
            return "First name is required."
        }
        if (request.ageYears !in 10..16) {
            return "Starting Academy age must be between 10 and 16."
        }
        if (request.isCustomClan && request.customClanName.trim().isBlank()) {
            return "Custom clan name is required when founding an original clan."
        }
        if (!request.isCustomClan && request.clan == null) {
            return "Please choose a clan or select Clanless."
        }
        return null
    }

    fun computeStartingProfile(
        request: CharacterCreationRequest,
        bloodlineLookup: (String?) -> BloodlineDefinition?
    ): ComputedStartingProfile {
        val cleanFirst = request.firstName.trim()
        val cleanCustomClan = request.customClanName.trim()
        val resolvedClanId = if (request.isCustomClan) {
            "custom_${cleanCustomClan.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}"
        } else {
            request.clan?.id ?: "clanless"
        }
        val resolvedClanName = if (request.isCustomClan) {
            if (cleanCustomClan.endsWith("Clan", ignoreCase = true)) cleanCustomClan else "$cleanCustomClan Clan"
        } else {
            request.clan?.name ?: "Clanless (Independent)"
        }
        val cleanSurname = request.surname.trim().ifBlank {
            if (request.isCustomClan) cleanCustomClan.removeSuffix("Clan").trim()
            else request.clan?.defaultSurname.orEmpty()
        }

        val clanHealth = if (request.isCustomClan) request.customClanFocus.healthBonus else (request.clan?.healthBonus ?: 0)
        val clanChakra = if (request.isCustomClan) request.customClanFocus.chakraBonus else (request.clan?.chakraBonus ?: 0)
        val clanStamina = if (request.isCustomClan) request.customClanFocus.staminaBonus else (request.clan?.staminaBonus ?: 0)
        val clanRyo = if (request.isCustomClan) 25 else (request.clan?.startingRyoBonus ?: 0)

        val bg = request.background
        val maxHealth = (BASE_HEALTH + clanHealth + bg.healthModifier).coerceAtLeast(80)
        val maxChakra = (BASE_CHAKRA + clanChakra + bg.chakraModifier).coerceAtLeast(60)
        val maxStamina = (BASE_STAMINA + clanStamina + bg.staminaModifier).coerceAtLeast(80)
        val startingRyo = (BASE_RYO + clanRyo + bg.startingRyoModifier).coerceAtLeast(MIN_STARTING_RYO)

        // Strict bloodline restriction: advanced/awakened bloodlines are NEVER granted at creation.
        val rawBloodlineId = if (request.isCustomClan) {
            if (request.customClanDormantBloodline) "custom_dormant_trait" else null
        } else {
            request.clan?.bloodlineId
        }
        val bloodlineDef = bloodlineLookup(rawBloodlineId)
        val safeStartingBloodlineStatus = when (bloodlineDef?.startingState) {
            BloodlineStatus.LATENT -> BloodlineStatus.LATENT
            BloodlineStatus.DORMANT -> BloodlineStatus.DORMANT
            else -> if (bloodlineDef != null) BloodlineStatus.DORMANT else BloodlineStatus.NONE
        }

        val resolvedBirthplace = request.birthplace.trim().ifBlank {
            "${request.village.name}, ${request.village.nation}"
        }
        val resolvedAppearance = request.appearanceDescription.trim().ifBlank {
            "Standard Academy attire with a focused gaze."
        }
        val resolvedFamilyHistory = request.familyHistory.trim().ifBlank {
            bg.familyHistoryTemplate
        }
        val fullName = "$cleanFirst $cleanSurname".trim()
        val bloodlineSentence = if (bloodlineDef != null) {
            " Though rumors of the ${bloodlineDef.name} linger in your blood, it remains ${safeStartingBloodlineStatus.displayName.lowercase()} and unawakened."
        } else {
            " Free of bloodline expectations, your strength will be forged strictly through skill and grit."
        }

        val openingBody = buildString {
            append("$fullName ($resolvedClanName, ${bg.name}) arrived at ${request.village.startingLocation} in ${request.village.name}. ")
            append(resolvedFamilyHistory)
            append(bloodlineSentence)
            append(" ${bg.narrativeHook}")
        }

        return ComputedStartingProfile(
            firstName = cleanFirst,
            surname = cleanSurname,
            gender = request.gender.trim().ifBlank { "Unspecified" },
            ageYears = request.ageYears,
            appearanceDescription = resolvedAppearance,
            personality = request.personality.trim().ifBlank { "Determined" },
            birthplace = resolvedBirthplace,
            clanId = resolvedClanId,
            clanName = resolvedClanName,
            isCustomClan = request.isCustomClan,
            customClanTradition = request.customClanTradition.trim(),
            backgroundId = bg.id,
            backgroundName = bg.name,
            familyHistory = resolvedFamilyHistory,
            bloodlineId = bloodlineDef?.id,
            bloodlineStatus = safeStartingBloodlineStatus,
            maxHealth = maxHealth,
            maxChakra = maxChakra,
            maxStamina = maxStamina,
            startingRyo = startingRyo,
            villageReputation = bg.reputationModifier,
            openingChronicleBody = openingBody
        )
    }
}
