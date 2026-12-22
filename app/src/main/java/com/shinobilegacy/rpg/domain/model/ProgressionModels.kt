package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ChakraElement(val displayName: String) {
    FIRE("Fire"),
    WIND("Wind"),
    LIGHTNING("Lightning"),
    EARTH("Earth"),
    WATER("Water");

    /**
     * Canonical Naruto elemental cycle:
     * Fire > Wind > Lightning > Earth > Water > Fire
     */
    fun strongAgainst(): ChakraElement = when (this) {
        FIRE -> WIND
        WIND -> LIGHTNING
        LIGHTNING -> EARTH
        EARTH -> WATER
        WATER -> FIRE
    }

    fun weakAgainst(): ChakraElement = when (this) {
        FIRE -> WATER
        WIND -> FIRE
        LIGHTNING -> WIND
        EARTH -> LIGHTNING
        WATER -> EARTH
    }

    fun effectivenessMultiplierAgainst(defender: ChakraElement): Float = when {
        this.strongAgainst() == defender -> 1.30f
        this.weakAgainst() == defender -> 0.75f
        else -> 1.00f
    }
}

@Serializable
enum class InjurySeverity(val displayName: String) {
    NONE("Healthy"),
    MINOR("Minor Injury"),
    SERIOUS("Serious Injury")
}

@Serializable
enum class CoreAttribute(val displayName: String) {
    STRENGTH("Strength"),
    SPEED("Speed"),
    INTELLIGENCE("Intelligence"),
    PERCEPTION("Perception"),
    ENDURANCE("Endurance"),
    DEXTERITY("Dexterity"),
    CHAKRA_CONTROL("Chakra Control")
}

@Serializable
enum class TrainingType(
    val displayName: String,
    val description: String,
    val daysCost: Int,
    val baseFatigueCost: Int,
    val baseXp: Long,
    val requiresMentor: Boolean = false
) {
    PHYSICAL("Physical Conditioning", "Builds Strength, Endurance, Health, and Stamina.", 1, 18, 35L),
    CHAKRA_CONTROL("Chakra Control", "Leaf/tree-walking drills to refine Chakra Control and Max Chakra.", 1, 14, 38L),
    NINJUTSU("Ninjutsu Training", "Hand-sign speed, elemental shaping, and Ninjutsu proficiency.", 1, 16, 40L),
    GENJUTSU("Genjutsu Training", "Illusion weaving, disruption, Intelligence, and Perception.", 1, 14, 38L),
    TAIJUTSU("Taijutsu Training", "Forms, footwork, Strength, and Speed.", 1, 20, 40L),
    WEAPON("Weapon Training", "Kenjutsu, Shurikenjutsu, and Dexterity precision.", 1, 16, 38L),
    MEDITATION("Meditation", "Calms chakra flow, restores Chakra, eases Fatigue, and hones Sensory.", 1, -18, 24L),
    SPARRING("Sparring", "Live combat drills for high XP, Taijutsu, Speed, and Perception (higher fatigue).", 1, 26, 55L),
    CLAN("Clan Training", "Lineage-tailored drills (or Independent Conditioning for Clanless).", 2, 22, 65L),
    SPECIALIZED("Specialized Training", "Mentor-guided Medical Ninjutsu, Fūinjutsu, or Sensory instruction.", 2, 20, 72L, requiresMentor = true)
}

@Serializable
data class MentorDefinition(
    val id: String,
    val name: String,
    val villageId: String,
    val clanId: String? = null,
    val rank: NinjaRank,
    val specialization: String,
    val trainingFocus: TrainingType,
    val personality: String,
    val availability: String,
    val minLevel: Int,
    val minChakraControl: Int,
    val minReputation: Int,
    val trainingBonusPercent: Int,
    val signatureTechniques: List<String>,
    val description: String
)

@Serializable
data class MentorCatalog(
    val schemaVersion: Int,
    val mentors: List<MentorDefinition>
)

data class CharacterProgressionState(
    val characterId: String,
    val strength: Int,
    val speed: Int,
    val intelligence: Int,
    val perception: Int,
    val endurance: Int,
    val dexterity: Int,
    val chakraControl: Int,
    val ninjutsu: Int,
    val genjutsu: Int,
    val taijutsu: Int,
    val kenjutsu: Int,
    val shurikenjutsu: Int,
    val medicalNinjutsu: Int,
    val fuinjutsu: Int,
    val sensory: Int,
    val unspentAttributePoints: Int,
    val fatigue: Int,
    val injurySeverity: InjurySeverity,
    val recoveryDaysRemaining: Int,
    val primaryElement: ChakraElement?,
    val secondaryElement: ChakraElement?,
    val affinityDiscovered: Boolean,
    val activeMentorId: String?,
    val mentorRelationship: Int,
    val totalTrainingSessions: Int,
    val lastTrainingType: TrainingType?,
    val consecutiveSameTrainingCount: Int,
    val completedMissionsCount: Int,
    val academyGraduated: Boolean
)

data class RankRequirementStatus(
    val targetRank: NinjaRank,
    val isSeparateAssignment: Boolean,
    val isEligibleNow: Boolean,
    val summary: String,
    val unmetReasons: List<String>
)

data class TrainingSessionOutcome(
    val trainingType: TrainingType,
    val daysElapsed: Int,
    val xpGained: Long,
    val levelsGained: Int,
    val diminishingReturnPercent: Int,
    val mentorBonusApplied: Boolean,
    val statGainsSummary: String,
    val injuryOccurred: InjurySeverity?,
    val narrativeSummary: String
)
