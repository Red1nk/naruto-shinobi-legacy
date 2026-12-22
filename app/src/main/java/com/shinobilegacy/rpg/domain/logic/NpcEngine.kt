package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.NpcInteractionOutcome
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import com.shinobilegacy.rpg.domain.model.NinjaRank

object NpcEngine {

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
        interaction: NpcInteractionType
    ): Triple<NpcStateEntity, String, NpcInteractionOutcome> {
        return when (interaction) {
            NpcInteractionType.TALK_KINDLY -> {
                val updated = state.copy(
                    friendship = (state.friendship + 10).coerceAtMost(100),
                    trust = (state.trust + 8).coerceAtMost(100),
                    hostility = (state.hostility - 6).coerceAtLeast(0)
                )
                val mem = "Shared a candid meal and conversation with ${def.name}."
                Triple(updated, mem, NpcInteractionOutcome(def.name, "You spoke warmly with ${def.name} (+10 Friendship, +8 Trust).", 15L))
            }
            NpcInteractionType.RESPECTFUL_SPAR -> {
                val updated = state.copy(
                    respect = (state.respect + 12).coerceAtMost(100),
                    rivalry = (state.rivalry + 8).coerceAtMost(100),
                    friendship = (state.friendship + 5).coerceAtMost(100),
                    teamSynergy = if (state.isTeammate) (state.teamSynergy + 8).coerceAtMost(100) else state.teamSynergy
                )
                val mem = "Exchanged sharp techniques in a respectful spar with ${def.name}."
                Triple(updated, mem, NpcInteractionOutcome(def.name, "Sparred with ${def.name} (+12 Respect, +8 Rivalry, +35 XP).", 35L))
            }
            NpcInteractionType.DECLARE_RIVALRY -> {
                val updated = state.copy(
                    rivalry = (state.rivalry + 22).coerceAtMost(100),
                    respect = (state.respect + 8).coerceAtMost(100)
                )
                val mem = "Challenged ${def.name} to an ongoing shinobi rivalry."
                Triple(updated, mem, NpcInteractionOutcome(def.name, "${def.name} accepted your rivalry (+22 Rivalry, +8 Respect).", 20L))
            }
            NpcInteractionType.DEEPEN_BOND -> {
                val canRomance = state.friendship >= 35 && state.hostility < 20
                val updated = if (canRomance) {
                    state.copy(
                        trust = (state.trust + 12).coerceAtMost(100),
                        romance = (state.romance + 16).coerceAtMost(100),
                        friendship = (state.friendship + 6).coerceAtMost(100)
                    )
                } else {
                    state.copy(trust = (state.trust + 4).coerceAtMost(100))
                }
                val mem = if (canRomance) "Exchanged a sincere personal promise with ${def.name}." else "Attempted to confide in ${def.name}."
                val summary = if (canRomance) {
                    "Your bond with ${def.name} deepened (+16 Romance, +12 Trust)."
                } else {
                    "${def.name} appreciates the gesture, though you need stronger Friendship (35+) first (+4 Trust)."
                }
                Triple(updated, mem, NpcInteractionOutcome(def.name, summary, 15L))
            }
            NpcInteractionType.PROVOKE -> {
                val updated = state.copy(
                    hostility = (state.hostility + 24).coerceAtMost(100),
                    friendship = (state.friendship - 15).coerceAtLeast(0),
                    trust = (state.trust - 12).coerceAtLeast(0),
                    romance = (state.romance - 20).coerceAtLeast(0)
                )
                val mem = "Provoked and insulted ${def.name} during a tense exchange."
                Triple(updated, mem, NpcInteractionOutcome(def.name, "${def.name} glared coldly and will remember your insult (+24 Hostility).", 0L))
            }
        }
    }

    /**
     * Lightweight background NPC life progression (aging + gradual rank advancement).
     */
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
