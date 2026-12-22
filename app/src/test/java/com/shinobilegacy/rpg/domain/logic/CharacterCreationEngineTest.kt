package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.domain.model.AdvancedBloodlineEvolution
import com.shinobilegacy.rpg.domain.model.BackgroundDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.CharacterCreationRequest
import com.shinobilegacy.rpg.domain.model.ClanDefinition
import com.shinobilegacy.rpg.domain.model.CustomClanFocus
import com.shinobilegacy.rpg.domain.model.StartingVillageOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterCreationEngineTest {

    private val konoha = StartingVillageOption(
        id = "konohagakure",
        name = "Hidden Leaf Village",
        nation = "Land of Fire",
        startingLocation = "Konoha Academy Courtyard",
        summary = "Forest village."
    )

    private val uchihaClan = ClanDefinition(
        id = "uchiha",
        name = "Uchiha Clan",
        defaultSurname = "Uchiha",
        nativeVillageId = "konohagakure",
        isEstablished = true,
        bloodlineId = "sharingan",
        history = "History",
        culture = "Culture",
        familyTraditions = "Traditions",
        startingAdvantages = "+5 Chakra",
        specialAbilities = "Dormant Sharingan",
        clanTechniques = listOf("Great Fireball"),
        uniqueProgressionPaths = "Police Corps",
        potentialMentors = listOf("Kenji"),
        clanRelationships = "Rivalry with Senju",
        specialStoryOpportunities = "Tablet",
        chakraBonus = 5,
        startingRyoBonus = 50
    )

    private val clanless = ClanDefinition(
        id = "clanless",
        name = "Clanless (Independent)",
        defaultSurname = "",
        nativeVillageId = null,
        isEstablished = false,
        bloodlineId = null,
        history = "Independent",
        culture = "Free",
        familyTraditions = "Self-made",
        startingAdvantages = "+100 Ryo",
        specialAbilities = "Unrestricted",
        clanTechniques = listOf("Academy Basics"),
        uniqueProgressionPaths = "Any",
        potentialMentors = listOf("Any"),
        clanRelationships = "Neutral",
        specialStoryOpportunities = "Forge own legend",
        healthBonus = 5,
        staminaBonus = 5,
        startingRyoBonus = 100
    )

    private val sharinganDef = BloodlineDefinition(
        id = "sharingan",
        name = "Sharingan",
        clanId = "uchiha",
        category = "Dojutsu",
        startingState = BloodlineStatus.DORMANT,
        description = "Copy Wheel Eye",
        awakeningRequirements = "Severe combat stress",
        advancedEvolution = AdvancedBloodlineEvolution("Mangekyo Sharingan", "Extraordinary loss")
    )

    private val orphanBackground = BackgroundDefinition(
        id = "orphan",
        name = "Orphan",
        summary = "Self-reliant",
        familyHistoryTemplate = "Raised in a village ward.",
        startingRyoModifier = -100,
        reputationModifier = -5,
        healthModifier = 5,
        chakraModifier = 0,
        staminaModifier = 10,
        relationshipTendency = "Guarded",
        narrativeHook = "No clan chains."
    )

    @Test
    fun validate_rejectsBlankFirstNameAndMissingCustomClanName() {
        val blankName = CharacterCreationRequest(
            firstName = "   ",
            surname = "",
            gender = "Male",
            ageYears = 12,
            appearanceDescription = "",
            personality = "Disciplined",
            birthplace = "",
            village = konoha,
            clan = clanless,
            isCustomClan = false,
            customClanName = "",
            customClanTradition = "",
            customClanFocus = CustomClanFocus.BALANCED,
            customClanDormantBloodline = false,
            background = orphanBackground,
            familyHistory = ""
        )
        assertNotNull(CharacterCreationEngine.validate(blankName))

        val blankCustomClan = blankName.copy(firstName = "Sora", isCustomClan = true, customClanName = "  ")
        assertNotNull(CharacterCreationEngine.validate(blankCustomClan))

        val valid = blankCustomClan.copy(customClanName = "Kurogane")
        assertNull(CharacterCreationEngine.validate(valid))
    }

    @Test
    fun computeStartingProfile_uchihaNeverStartsWithAwakenedSharingan() {
        val request = CharacterCreationRequest(
            firstName = "Ren",
            surname = "",
            gender = "Male",
            ageYears = 12,
            appearanceDescription = "",
            personality = "Quiet Strategist",
            birthplace = "",
            village = konoha,
            clan = uchihaClan,
            isCustomClan = false,
            customClanName = "",
            customClanTradition = "",
            customClanFocus = CustomClanFocus.BALANCED,
            customClanDormantBloodline = false,
            background = orphanBackground,
            familyHistory = ""
        )

        // Even if a misconfigured bloodline tried to pass AWAKENED, engine forces DORMANT.
        val profile = CharacterCreationEngine.computeStartingProfile(request) {
            sharinganDef.copy(startingState = BloodlineStatus.AWAKENED)
        }

        assertEquals("Uchiha", profile.surname)
        assertEquals("sharingan", profile.bloodlineId)
        assertEquals(BloodlineStatus.DORMANT, profile.bloodlineStatus)
        assertEquals(85, profile.maxChakra)
        assertEquals(200L, profile.startingRyo)
        assertEquals(-5, profile.villageReputation)
    }

    @Test
    fun computeStartingProfile_clanlessAndCustomClanWorkCleanly() {
        val clanlessReq = CharacterCreationRequest(
            firstName = "Aoi",
            surname = "Sato",
            gender = "Female",
            ageYears = 13,
            appearanceDescription = "Short hair.",
            personality = "Pragmatic",
            birthplace = "Fire Border Town",
            village = konoha,
            clan = clanless,
            isCustomClan = false,
            customClanName = "",
            customClanTradition = "",
            customClanFocus = CustomClanFocus.BALANCED,
            customClanDormantBloodline = false,
            background = orphanBackground,
            familyHistory = ""
        )
        val clanlessProfile = CharacterCreationEngine.computeStartingProfile(clanlessReq) { null }
        assertNull(clanlessProfile.bloodlineId)
        assertEquals(BloodlineStatus.NONE, clanlessProfile.bloodlineStatus)
        assertEquals(250L, clanlessProfile.startingRyo)
        assertTrue(clanlessProfile.openingChronicleBody.contains("Aoi Sato"))

        val customReq = clanlessReq.copy(
            surname = "",
            clan = null,
            isCustomClan = true,
            customClanName = "Kurogane",
            customClanTradition = "Forge steel and discipline.",
            customClanFocus = CustomClanFocus.CHAKRA_ARTS,
            customClanDormantBloodline = true
        )
        val customProfile = CharacterCreationEngine.computeStartingProfile(customReq) {
            BloodlineDefinition(
                id = "custom_dormant_trait",
                name = "Dormant Hereditary Resonance",
                clanId = "custom",
                category = "Original Lineage",
                startingState = BloodlineStatus.DORMANT,
                description = "Subtle resonance",
                awakeningRequirements = "Level 15+",
                advancedEvolution = AdvancedBloodlineEvolution("Perfected Art", "Level 35+")
            )
        }
        assertEquals("custom_kurogane", customProfile.clanId)
        assertEquals("Kurogane Clan", customProfile.clanName)
        assertEquals("Kurogane", customProfile.surname)
        assertEquals(BloodlineStatus.DORMANT, customProfile.bloodlineStatus)
    }
}
