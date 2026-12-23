package com.shinobilegacy.rpg.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MissionRank(val displayName: String) {
    D("D-Rank"),
    C("C-Rank"),
    B("B-Rank"),
    A("A-Rank"),
    S("S-Rank")
}

@Serializable
enum class MissionCategory(val displayName: String) {
    TRAINING("Training"),
    ESCORT("Escort"),
    INVESTIGATION("Investigation"),
    ASSASSINATION("Assassination"),
    RESCUE("Rescue"),
    INTELLIGENCE("Intelligence"),
    SURVIVAL("Survival"),
    POLITICAL("Political"),
    CLAN("Clan"),
    PERSONAL("Personal"),
    ROGUE("Rogue Contract"),
    MAIN_STORY("Main Storyline")
}

@Serializable
enum class MissionStatus(val displayName: String) {
    COMPLETED("Completed"),
    FAILED("Failed"),
    ABANDONED("Abandoned")
}

@Serializable
data class MissionPreludeChoice(
    val id: String,
    val dialogueOption: String,
    val responseDialogue: String,
    val sceneTwist: String,
    val climaxDifficultyDelta: Int = 0,
    val bonusRyoDelta: Long = 0L,
    val reputationDelta: Int = 0
)

@Serializable
data class MissionPreludeScene(
    val speakerName: String,
    val speakerRole: String,
    val settingText: String,
    val openingDialogue: String,
    val choices: List<MissionPreludeChoice>
)

@Serializable
data class MissionDecisionChoice(
    val id: String,
    val label: String,
    val statCheck: String,
    val difficulty: Int,
    val successNarrative: String,
    val failureNarrative: String,
    val bonusRyo: Long = 0L,
    val reputationDelta: Int = 0,
    val bountyDelta: Long = 0L,
    val healthDeltaOnFail: Int = 0
)

@Serializable
data class MissionDefinition(
    val id: String,
    val title: String,
    val description: String,
    val objectives: String,
    val rank: MissionRank,
    val category: MissionCategory,
    val minRank: NinjaRank,
    val minLevel: Int,
    val locationName: String,
    val participants: String,
    val ryoReward: Long,
    val xpReward: Long,
    val reputationReward: Int,
    val riskLevel: String,
    val daysRequired: Int,
    val isRogueOnly: Boolean = false,
    val requiredClanId: String? = null,
    val storyArcId: String? = null,
    val storyChapter: Int = 0,
    val preludeScene: MissionPreludeScene? = null,
    val choices: List<MissionDecisionChoice>
)

@Serializable
data class MissionCatalog(
    val schemaVersion: Int,
    val missions: List<MissionDefinition>
)

data class MissionResolutionResult(
    val missionTitle: String,
    val status: MissionStatus,
    val chosenLabel: String,
    val xpGained: Long,
    val ryoDelta: Long,
    val reputationDelta: Int,
    val bountyDelta: Long,
    val healthDelta: Int,
    val daysElapsed: Int,
    val narrative: String
)
