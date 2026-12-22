package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.NpcInteractionOutcome
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import com.shinobilegacy.rpg.domain.model.NinjaRank
import kotlin.math.abs
import kotlin.random.Random

data class NpcInteractionValidation(
    val errorMessage: String? = null,
    val ryoCost: Long = 0L,
    val staminaCost: Int = 0,
    val fatigueCost: Int = 0
)

object NpcEngine {
    const val INTERACTION_COOLDOWN_DAYS = 7
    const val MAX_TEAMMATE_AGE_GAP = 3

    fun absoluteDay(year: Int, month: Int, day: Int): Int = (year * 360) + (month * 30) + day

    fun cooldownDaysRemaining(state: NpcStateEntity, currentAbsDay: Int): Int {
        val elapsed = currentAbsDay - state.lastInteractedAbsDay
        return (INTERACTION_COOLDOWN_DAYS - elapsed).coerceAtLeast(0)
    }

    fun checkTeamRecruitEligibility(
        playerAge: Int,
        def: NpcDefinition,
        state: NpcStateEntity
    ): String? {
        if (state.hostility >= 35) {
            return "${def.name} is hostile toward you and refuses to serve on the same squad."
        }
        if (def.isJoninSensei && !def.isTeamEligible) {
            if (state.respect < 25 && state.trust < 25) {
                return "${def.name} requires Respect 25+ or Trust 25+ before leading your squad."
            }
            return null
        }
        val ageGap = abs(playerAge - state.ageYears)
        if (ageGap > MAX_TEAMMATE_AGE_GAP) {
            return "Age gap too wide (${state.ageYears} vs. your age $playerAge): peer teammates must be within ±$MAX_TEAMMATE_AGE_GAP years."
        }
        if (state.friendship < 20 && state.trust < 20) {
            return "${def.name} requires Friendship 20+ or Trust 20+ before joining your squad."
        }
        return null
    }

    fun validateInteraction(
        playerAge: Int,
        playerRyo: Long,
        playerStamina: Int,
        playerFatigue: Int,
        def: NpcDefinition,
        state: NpcStateEntity,
        interaction: NpcInteractionType,
        currentAbsDay: Int
    ): NpcInteractionValidation {
        val cdLeft = cooldownDaysRemaining(state, currentAbsDay)
        if (cdLeft > 0) {
            return NpcInteractionValidation(
                errorMessage = "${def.name} is busy with shinobi duties. Available again in $cdLeft in-game day(s)."
            )
        }
        return when (interaction) {
            NpcInteractionType.TALK_KINDLY -> {
                if (playerRyo < 25L) {
                    NpcInteractionValidation(errorMessage = "Sharing a meal costs 25 Ryō (you have $playerRyo Ryō).")
                } else {
                    NpcInteractionValidation(ryoCost = 25L)
                }
            }
            NpcInteractionType.RESPECTFUL_SPAR -> {
                if (playerStamina < 20 || playerFatigue >= 85) {
                    NpcInteractionValidation(errorMessage = "Too exhausted to spar (need 20+ Stamina and <85% Fatigue).")
                } else {
                    NpcInteractionValidation(staminaCost = 20, fatigueCost = 14)
                }
            }
            NpcInteractionType.DECLARE_RIVALRY -> {
                if (state.respect < 20) {
                    NpcInteractionValidation(errorMessage = "${def.name} doesn't take your challenge seriously yet (requires Respect 20+).")
                } else {
                    NpcInteractionValidation()
                }
            }
            NpcInteractionType.DEEPEN_BOND -> {
                val ageAppropriate = (playerAge >= 18 && state.ageYears >= 18) || abs(playerAge - state.ageYears) <= 4
                if (!ageAppropriate) {
                    NpcInteractionValidation(errorMessage = "Romantic bonding is unavailable across this age gap.")
                } else if (state.friendship < 40 || state.trust < 35 || state.hostility >= 15) {
                    NpcInteractionValidation(errorMessage = "Requires Friendship 40+, Trust 35+, and Hostility < 15.")
                } else {
                    NpcInteractionValidation()
                }
            }
            NpcInteractionType.PROVOKE -> NpcInteractionValidation()
        }
    }

    fun relationshipLabel(state: NpcStateEntity): String = when {
        state.hostility >= 45 -> "Hostile"
        state.romance >= 45 -> "Romantic Interest"
        state.rivalry >= 45 && state.respect >= 30 -> "Fierce Rival"
        state.friendship >= 60 && state.trust >= 50 -> "Trusted Ally"
        state.friendship >= 30 -> "Friend"
        state.respect >= 35 -> "Respected Peer"
        else -> "Acquaintance"
    }

    fun buildContextualGreeting(
        def: NpcDefinition,
        state: NpcStateEntity,
        memories: List<NpcMemoryEntity>,
        playerReputation: Int
    ): String {
        val base = when {
            state.hostility >= 35 -> def.greetingHostile
            state.friendship >= 35 || state.trust >= 35 -> def.greetingFriendly
            else -> def.greetingNeutral
        }
        val latestMemory = memories.firstOrNull()
        val memoryLine = when (latestMemory?.memoryType) {
            NpcMemoryType.INSULT -> " \"I still remember your sharp words (${latestMemory.inGameDate}).\""
            NpcMemoryType.SPARRED -> " \"Our last spar left me thinking about new counters.\""
            NpcMemoryType.RIVALRY -> " \"Don't think I've fallen behind since we declared our rivalry.\""
            NpcMemoryType.PROMISE -> " \"I've kept our promise in mind every day since.\""
            NpcMemoryType.SHARED_MISSION -> " \"We moved well together on our last squad drill.\""
            else -> ""
        }
        val repNote = when {
            playerReputation <= -40 && def.villageId != "otogakure" -> " (Eyes you warily due to your low village reputation.)"
            playerReputation >= 30 -> " (Nods with recognition of your growing village reputation.)"
            else -> ""
        }
        return "$base$memoryLine$repNote"
    }

    fun applyInteraction(
        def: NpcDefinition,
        state: NpcStateEntity,
        interaction: NpcInteractionType,
        currentAbsDay: Int,
        playerIntelligence: Int = 10,
        playerTaijutsu: Int = 10,
        playerReputation: Int = 0,
        random: Random = Random.Default
    ): Triple<NpcStateEntity, String, NpcInteractionOutcome> {
        val roll = random.nextInt(1, 21)
        val withCooldown = state.copy(lastInteractedAbsDay = currentAbsDay)

        return when (interaction) {
            NpcInteractionType.TALK_KINDLY -> {
                val score = roll + (playerIntelligence / 3) + (playerReputation / 15) - (state.hostility / 5)
                if (score >= 13) {
                    val updated = withCooldown.copy(
                        friendship = (state.friendship + 7).coerceAtMost(100),
                        trust = (state.trust + 6).coerceAtMost(100),
                        hostility = (state.hostility - 5).coerceAtLeast(0)
                    )
                    Triple(updated, "Shared a genuine meal and conversation with ${def.name}.", NpcInteractionOutcome(def.name, "Good conversation with ${def.name} (-25 Ryō, +7 Friendship, +6 Trust). Busy for 7 days.", 12L))
                } else {
                    val updated = withCooldown.copy(
                        friendship = (state.friendship + 2).coerceAtMost(100),
                        hostility = (state.hostility - 2).coerceAtLeast(0)
                    )
                    Triple(updated, "Had a brief, guarded conversation with ${def.name}.", NpcInteractionOutcome(def.name, "${def.name} stayed somewhat guarded (-25 Ryō, +2 Friendship). Busy for 7 days.", 6L))
                }
            }
            NpcInteractionType.RESPECTFUL_SPAR -> {
                val targetDiff = 10 + (state.rank.tier * 4)
                val score = (roll / 2) + playerTaijutsu
                if (score >= targetDiff) {
                    val updated = withCooldown.copy(
                        respect = (state.respect + 8).coerceAtMost(100),
                        rivalry = (state.rivalry + 6).coerceAtMost(100),
                        friendship = (state.friendship + 3).coerceAtMost(100),
                        teamSynergy = if (state.isTeammate) (state.teamSynergy + 6).coerceAtMost(100) else state.teamSynergy
                    )
                    Triple(updated, "Held your own in a sharp spar with ${def.name}.", NpcInteractionOutcome(def.name, "Impressive spar with ${def.name} (+8 Respect, +6 Rivalry, +30 XP). Busy for 7 days.", 30L))
                } else {
                    val updated = withCooldown.copy(
                        respect = (state.respect + 3).coerceAtMost(100),
                        rivalry = (state.rivalry + 3).coerceAtMost(100)
                    )
                    Triple(updated, "Was outmatched in a tough spar with ${def.name}, learning from the defeat.", NpcInteractionOutcome(def.name, "${def.name} outclassed you in the spar (+3 Respect, +18 XP). Train harder and try again in 7 days.", 18L))
                }
            }
            NpcInteractionType.DECLARE_RIVALRY -> {
                val score = roll + (state.respect / 5)
                if (score >= 12) {
                    val updated = withCooldown.copy(
                        rivalry = (state.rivalry + 14).coerceAtMost(100),
                        respect = (state.respect + 5).coerceAtMost(100)
                    )
                    Triple(updated, "Challenged ${def.name} to an ongoing shinobi rivalry.", NpcInteractionOutcome(def.name, "${def.name} accepted your rivalry (+14 Rivalry, +5 Respect).", 15L))
                } else {
                    val updated = withCooldown.copy(rivalry = (state.rivalry + 4).coerceAtMost(100))
                    Triple(updated, "Issued a rivalry challenge that ${def.name} met with skepticism.", NpcInteractionOutcome(def.name, "${def.name} smirked—'Prove it on missions first.' (+4 Rivalry).", 5L))
                }
            }
            NpcInteractionType.DEEPEN_BOND -> {
                val score = roll + (state.trust / 10) + (playerIntelligence / 4)
                if (score >= 14) {
                    val updated = withCooldown.copy(
                        trust = (state.trust + 8).coerceAtMost(100),
                        romance = (state.romance + 11).coerceAtMost(100),
                        friendship = (state.friendship + 4).coerceAtMost(100)
                    )
                    Triple(updated, "Exchanged a sincere personal promise with ${def.name}.", NpcInteractionOutcome(def.name, "Your bond with ${def.name} deepened (+11 Romance, +8 Trust).", 10L))
                } else {
                    val updated = withCooldown.copy(trust = (state.trust + 3).coerceAtMost(100))
                    Triple(updated, "Spoke earnestly with ${def.name}, who listened thoughtfully.", NpcInteractionOutcome(def.name, "${def.name} appreciated your honesty but needs more time (+3 Trust).", 5L))
                }
            }
            NpcInteractionType.PROVOKE -> {
                val updated = withCooldown.copy(
                    hostility = (state.hostility + 24).coerceAtMost(100),
                    friendship = (state.friendship - 15).coerceAtLeast(0),
                    trust = (state.trust - 12).coerceAtLeast(0),
                    romance = (state.romance - 20).coerceAtLeast(0)
                )
                Triple(updated, "Provoked and insulted ${def.name} during a tense exchange.", NpcInteractionOutcome(def.name, "${def.name} glared coldly and will remember your insult (+24 Hostility).", 0L))
            }
        }
    }

    fun simulateNpcAging(state: NpcStateEntity, yearsPassed: Int): NpcStateEntity {
        if (yearsPassed <= 0 || !state.isAlive) return state
        val newAge = state.ageYears + yearsPassed
        val promotedRank = when {
            state.rank == NinjaRank.GENIN && newAge >= 16 -> NinjaRank.CHUNIN
            state.rank == NinjaRank.CHUNIN && newAge >= 21 -> NinjaRank.JONIN
            else -> state.rank
        }
        return state.copy(
            ageYears = newAge,
            rank = promotedRank,
            statusNote = if (promotedRank != state.rank) "Promoted to ${promotedRank.displayName}" else state.statusNote
        )
    }
}
