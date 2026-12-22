package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.LegacyInheritanceBundle
import com.shinobilegacy.rpg.domain.model.SuccessorMode

object LegacyEngine {

    /**
     * Computes realistic, balanced generational legacy effects.
     * Descendants NEVER inherit high stats, levels, or awakened bloodlines—only
     * partial resources, reputation echo, clan standing, and dormant lineage potential.
     */
    fun computeSuccessorInheritance(
        predecessor: DeathRecordEntity,
        predecessorRyo: Long,
        predecessorReputation: Int,
        predecessorClanId: String,
        predecessorBloodlineId: String?,
        mode: SuccessorMode,
        successorName: String
    ): LegacyInheritanceBundle {
        return when (mode) {
            SuccessorMode.BIOLOGICAL_CHILD -> {
                val ryo = (250L + (predecessorRyo * 0.35).toLong()).coerceIn(250L, 1_500L)
                val rep = (predecessorReputation * 0.25).toInt().coerceIn(-15, 25)
                val blStatus = if (predecessorBloodlineId != null) BloodlineStatus.DORMANT else BloodlineStatus.NONE
                LegacyInheritanceBundle(
                    inheritedRyo = ryo,
                    inheritedReputation = rep,
                    inheritedClanId = predecessorClanId,
                    inheritedClanName = predecessor.clanName,
                    inheritedBloodlineId = predecessorBloodlineId,
                    inheritedBloodlineStatus = blStatus,
                    legacyChronicleNote = "$successorName begins their shinobi path carrying the memory of their fallen parent, ${predecessor.fullName} (${predecessor.rankAtDeath.displayName}). Inherited modest family savings ($ryo Ryō) and family standing, while all techniques and strength must be earned anew."
                )
            }
            SuccessorMode.CLAN_RELATIVE -> {
                val ryo = (250L + (predecessorRyo * 0.20).toLong()).coerceIn(250L, 900L)
                val rep = (predecessorReputation * 0.15).toInt().coerceIn(-10, 15)
                val blStatus = if (predecessorBloodlineId != null) BloodlineStatus.DORMANT else BloodlineStatus.NONE
                LegacyInheritanceBundle(
                    inheritedRyo = ryo,
                    inheritedReputation = rep,
                    inheritedClanId = predecessorClanId,
                    inheritedClanName = predecessor.clanName,
                    inheritedBloodlineId = predecessorBloodlineId,
                    inheritedBloodlineStatus = blStatus,
                    legacyChronicleNote = "$successorName steps forward from the ${predecessor.clanName} to uphold the legacy left behind by ${predecessor.fullName}."
                )
            }
            SuccessorMode.NEW_IN_SAME_WORLD -> {
                LegacyInheritanceBundle(
                    inheritedRyo = 250L,
                    inheritedReputation = 0,
                    inheritedClanId = "clanless",
                    inheritedClanName = "Clanless (Independent)",
                    inheritedBloodlineId = null,
                    inheritedBloodlineStatus = BloodlineStatus.NONE,
                    legacyChronicleNote = "$successorName enters the same living shinobi world shaped by past generations—including the history of ${predecessor.fullName}."
                )
            }
        }
    }
}
