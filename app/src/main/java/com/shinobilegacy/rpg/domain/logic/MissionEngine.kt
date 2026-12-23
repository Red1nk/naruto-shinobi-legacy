package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.MissionCategory
import com.shinobilegacy.rpg.domain.model.MissionDecisionChoice
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.MissionPreludeChoice
import com.shinobilegacy.rpg.domain.model.MissionPreludeScene
import com.shinobilegacy.rpg.domain.model.MissionRank
import com.shinobilegacy.rpg.domain.model.MissionResolutionResult
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import kotlin.random.Random

object MissionEngine {

    fun checkEligibility(
        mission: MissionDefinition,
        character: CharacterEntity,
        resolvedMissionOutcomes: Map<String, MissionStatus>
    ): String? {
        if (mission.isRogueOnly && !character.isRogue) {
            return "Available only to Rogue Ninja."
        }
        if (!mission.isRogueOnly && character.isRogue && mission.category != MissionCategory.MAIN_STORY) {
            return "Village Mission Desk refuses contracts to Wanted Rogue Ninja."
        }
        if (character.rank.tier < mission.minRank.tier) {
            return "Requires ${mission.minRank.displayName} rank or higher."
        }
        if (character.level < mission.minLevel) {
            return "Requires Level ${mission.minLevel}+ (currently ${character.level})."
        }
        if (mission.requiredClanId != null && character.clanId != mission.requiredClanId) {
            return "Restricted to ${mission.requiredClanId} clan members."
        }
        // No mission (story, village, clan, rogue, or sandbox contract) may be repeated once resolved.
        val existingStatus = resolvedMissionOutcomes[mission.id]
        if (existingStatus == MissionStatus.COMPLETED || existingStatus == MissionStatus.FAILED) {
            return if (mission.storyArcId != null) {
                "Story chapter resolved (${existingStatus.displayName}) — your choices shaped the timeline."
            } else {
                "Contract already resolved (${existingStatus.displayName}) — cannot be repeated."
            }
        }
        if (mission.storyArcId != null && mission.storyChapter > 1) {
            val prevChapterId = "story_accord_ch${mission.storyChapter - 1}"
            val prevStatus = resolvedMissionOutcomes[prevChapterId]
            val prevResolved = prevStatus == MissionStatus.COMPLETED || prevStatus == MissionStatus.FAILED
            if (!prevResolved) {
                return "Resolve Story Chapter ${mission.storyChapter - 1} first."
            }
        }
        return null
    }

    /**
     * Computes how earlier story chapter outcomes dynamically reshape the difficulty and briefing
     * of later chapters (both success AND failure carry lasting consequences).
     */
    fun storyBranchModifier(
        mission: MissionDefinition,
        resolvedMissionOutcomes: Map<String, MissionStatus>
    ): Pair<Int, String?> {
        if (mission.storyArcId != "shattered_accord") return 0 to null
        return when (mission.storyChapter) {
            2 -> when (resolvedMissionOutcomes["story_accord_ch1"]) {
                MissionStatus.FAILED -> 2 to "Consequence of Ch.1 Failure: The Ash-Vow Syndicate escaped Kannabi Crossing with the forged seals. Guards at Three-Wolves Summit are heavily reinforced (+2 Difficulty)."
                MissionStatus.COMPLETED -> -1 to "Consequence of Ch.1 Success: Your Kannabi Crossing intel exposed Kurogami's courier routes, giving you a tactical edge (-1 Difficulty)."
                else -> 0 to null
            }
            3 -> {
                val ch1Failed = resolvedMissionOutcomes["story_accord_ch1"] == MissionStatus.FAILED
                val ch2Failed = resolvedMissionOutcomes["story_accord_ch2"] == MissionStatus.FAILED
                when {
                    ch1Failed && ch2Failed -> 3 to "Dire Timeline Consequence: Both the forged seals and the Iron peace talks were lost. Kurogami's barrier-breaker is nearly fully charged (+3 Difficulty)!"
                    ch2Failed -> 2 to "Consequence of Ch.2 Failure: Peace talks collapsed after the botched extraction. Kurogami holds the high ground at the Valley (+2 Difficulty)."
                    !ch1Failed && !ch2Failed -> -2 to "Consequence of Ch.1 & Ch.2 Success: Allied scouts and Mediator Takeshi's warning disrupted Kurogami's preparations (-2 Difficulty)."
                    else -> 0 to "Mixed Timeline Consequence: Kurogami awaits at the Valley of the End amid fragile border tensions."
                }
            }
            else -> 0 to null
        }
    }

    /**
     * Returns the mission's authored opening scene & dialogue, or generates a contextual
     * interactive prelude for procedural sandbox contracts so every mission has dialogue & buildup.
     */
    fun getPreludeScene(mission: MissionDefinition): MissionPreludeScene {
        mission.preludeScene?.let { return it }
        return MissionPreludeScene(
            speakerName = if (mission.isRogueOnly) "Broker Sazuki" else "Mission Desk Officer",
            speakerRole = if (mission.isRogueOnly) "Underground Handler" else "Village Dispatch",
            settingText = "You arrive at ${mission.locationName}. ${mission.description}",
            openingDialogue = if (mission.isRogueOnly) {
                "\"No sloppy trails on '${mission.title}'. How do you want to open this job before the target catches on?\""
            } else {
                "\"Stay sharp out there on '${mission.title}'. Before you move on the objective, how will you read the situation?\""
            },
            choices = listOf(
                MissionPreludeChoice(
                    id = "prelude_recon",
                    dialogueOption = "\"Give me every patrol detail first—I'll scout the ground before moving.\"",
                    responseDialogue = "\"Smart shinobi live longer. Here are the latest flank timings and blind spots.\"",
                    sceneTwist = "Your careful reconnaissance reveals an opening in the enemy's guard (-1 Climax Difficulty).",
                    climaxDifficultyDelta = -1
                ),
                MissionPreludeChoice(
                    id = "prelude_bold",
                    dialogueOption = "\"We're wasting daylight. I'll press the initiative and claim hazard pay.\"",
                    responseDialogue = "\"Confident, aren't you? Bring back results and I'll add a bonus out of the contingency pouch.\"",
                    sceneTwist = "Moving fast catches them off-balance but leaves less time to prepare (+1 Climax Difficulty, +45 Bonus Ryō).",
                    climaxDifficultyDelta = 1,
                    bonusRyoDelta = 45L
                )
            )
        )
    }

    fun resolveChoice(
        mission: MissionDefinition,
        choice: MissionDecisionChoice,
        character: CharacterEntity,
        progression: CharacterProgressionEntity,
        difficultyModifier: Int = 0,
        preludeChoice: MissionPreludeChoice? = null,
        random: Random = Random.Default
    ): MissionResolutionResult {
        val statValue = readStat(progression, choice.statCheck)
        val roll = random.nextInt(1, 21)
        val total = statValue + (roll / 2) + (character.level / 3)
        val preludeDiff = preludeChoice?.climaxDifficultyDelta ?: 0
        val effectiveDifficulty = (choice.difficulty + difficultyModifier + preludeDiff).coerceAtLeast(8)
        val succeeded = total >= effectiveDifficulty
        val preludeRyo = preludeChoice?.bonusRyoDelta ?: 0L
        val preludeRep = preludeChoice?.reputationDelta ?: 0

        return if (succeeded) {
            MissionResolutionResult(
                missionTitle = mission.title,
                status = MissionStatus.COMPLETED,
                chosenLabel = choice.label,
                xpGained = mission.xpReward,
                ryoDelta = (mission.ryoReward + choice.bonusRyo + preludeRyo).coerceAtLeast(0L),
                reputationDelta = mission.reputationReward + choice.reputationDelta + preludeRep,
                bountyDelta = if (character.isRogue) choice.bountyDelta else 0L,
                healthDelta = 0,
                daysElapsed = mission.daysRequired,
                narrative = choice.successNarrative
            )
        } else {
            val consequenceSuffix = if (mission.storyArcId != null) {
                when (mission.storyChapter) {
                    1 -> " The Ash-Vow Syndicate escapes with the forged seals—border tensions spike, and the story moves forward into a more dangerous Chapter 2!"
                    2 -> " Peace talks at the Land of Iron collapse—Kurogami gains precious time at the Valley of the End as the story advances to Chapter 3!"
                    3 -> " Kurogami's barrier-breaker partially detonates, shaking village defenses and plunging the border into a lasting crisis. The Shattered Accord ends on a dark note."
                    else -> ""
                }
            } else ""
            MissionResolutionResult(
                missionTitle = mission.title,
                status = MissionStatus.FAILED,
                chosenLabel = choice.label,
                xpGained = (mission.xpReward / 2).coerceAtLeast(25L),
                ryoDelta = 0L,
                reputationDelta = (if (mission.storyChapter == 3) -10 else -4) + preludeRep,
                bountyDelta = 0L,
                healthDelta = choice.healthDeltaOnFail,
                daysElapsed = mission.daysRequired,
                narrative = choice.failureNarrative + consequenceSuffix
            )
        }
    }

    /**
     * Deterministic offline procedural sandbox mission generator (zero external AI).
     * Refreshes naturally as world calendar days advance.
     */
    fun generateSandboxMissions(
        worldSeed: Long,
        currentYear: Int,
        currentMonth: Int,
        currentDay: Int,
        characterRank: NinjaRank,
        isRogue: Boolean,
        locationName: String
    ): List<MissionDefinition> {
        val cycleBucket = (currentYear * 360 + currentMonth * 30 + currentDay) / 3
        val rng = Random(worldSeed xor cycleBucket.toLong() xor if (isRogue) 0x55AA else 0x1234)

        val templates = if (isRogue) {
            listOf(
                Triple("Smuggle Forbidden Scroll Case", MissionCategory.ROGUE, MissionRank.C),
                Triple("Eliminate Rival Bounty Tracker", MissionCategory.ASSASSINATION, MissionRank.B),
                Triple("Extract Black-Market Informant", MissionCategory.RESCUE, MissionRank.C)
            )
        } else {
            listOf(
                Triple("Track Missing Border Scout", MissionCategory.INVESTIGATION, MissionRank.C),
                Triple("Escort Diplomatic Envoy", MissionCategory.ESCORT, MissionRank.C),
                Triple("Clear Bandit Camp Near $locationName", MissionCategory.SURVIVAL, MissionRank.D),
                Triple("Recover Stolen Clan Seal", MissionCategory.RESCUE, MissionRank.B),
                Triple("Gather Rival Patrol Schedules", MissionCategory.INTELLIGENCE, MissionRank.B)
            )
        }

        val chosen = templates.shuffled(rng).take(3)
        return chosen.mapIndexed { idx, (baseTitle, cat, rank) ->
            val diffBase = when (rank) {
                MissionRank.D -> 11
                MissionRank.C -> 15
                MissionRank.B -> 20
                MissionRank.A -> 26
                MissionRank.S -> 34
            }
            val ryo = when (rank) {
                MissionRank.D -> 110L
                MissionRank.C -> 240L
                MissionRank.B -> 460L
                MissionRank.A -> 880L
                MissionRank.S -> 1600L
            }
            val xp = when (rank) {
                MissionRank.D -> 65L
                MissionRank.C -> 130L
                MissionRank.B -> 240L
                MissionRank.A -> 420L
                MissionRank.S -> 750L
            }
            MissionDefinition(
                id = "sandbox_${cycleBucket}_$idx",
                title = baseTitle,
                description = "Time-sensitive field contract posted near $locationName based on current border conditions.",
                objectives = "Complete the assignment cleanly and report back.",
                rank = rank,
                category = cat,
                minRank = if (rank == MissionRank.B && !isRogue) NinjaRank.GENIN else NinjaRank.ACADEMY_STUDENT,
                minLevel = if (rank == MissionRank.B) 5 else 1,
                locationName = locationName,
                participants = if (isRogue) "Solo Rogue" else "Village Operative",
                ryoReward = ryo,
                xpReward = xp,
                reputationReward = if (isRogue) -4 else 5,
                riskLevel = if (rank == MissionRank.D) "Low" else if (rank == MissionRank.C) "Moderate" else "High",
                daysRequired = if (rank == MissionRank.D) 1 else 2,
                isRogueOnly = isRogue,
                choices = listOf(
                    MissionDecisionChoice(
                        id = "tactical_approach",
                        label = "Execute using stealth, reconnaissance, and careful timing",
                        statCheck = "perception",
                        difficulty = diffBase,
                        successNarrative = "Your patient approach pays off—you complete '$baseTitle' without alerting hostile patrols.",
                        failureNarrative = "A sudden shift in patrols forces a hasty withdrawal before you can finish cleanly.",
                        bonusRyo = 45L,
                        reputationDelta = if (isRogue) 0 else 3,
                        bountyDelta = if (isRogue) 150L else 0L,
                        healthDeltaOnFail = -10
                    ),
                    MissionDecisionChoice(
                        id = "decisive_force",
                        label = "Press the objective directly with decisive Ninjutsu & Taijutsu",
                        statCheck = "ninjutsu",
                        difficulty = diffBase + 1,
                        successNarrative = "You overpower resistance and finish '$baseTitle' ahead of schedule.",
                        failureNarrative = "Stiffer resistance than expected leaves you bruised and empty-handed.",
                        bonusRyo = 70L,
                        reputationDelta = if (isRogue) -2 else 2,
                        bountyDelta = if (isRogue) 220L else 0L,
                        healthDeltaOnFail = -18
                    )
                )
            )
        }
    }

    private fun readStat(p: CharacterProgressionEntity, statName: String): Int = when (statName) {
        "strength" -> p.strength
        "speed" -> p.speed
        "intelligence" -> p.intelligence
        "perception" -> p.perception
        "endurance" -> p.endurance
        "dexterity" -> p.dexterity
        "chakraControl" -> p.chakraControl
        "ninjutsu" -> p.ninjutsu
        "genjutsu" -> p.genjutsu
        "taijutsu" -> p.taijutsu
        "kenjutsu" -> p.kenjutsu
        "shurikenjutsu" -> p.shurikenjutsu
        "medicalNinjutsu" -> p.medicalNinjutsu
        "fuinjutsu" -> p.fuinjutsu
        "sensory" -> p.sensory
        else -> 10
    }
}
