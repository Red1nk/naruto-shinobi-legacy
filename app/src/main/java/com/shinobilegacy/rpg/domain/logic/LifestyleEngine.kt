package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank

data class LifestyleMilestone(
    val id: String,
    val title: String,
    val pathName: String,
    val description: String,
    val achieved: Boolean
)

object LifestyleEngine {

    fun evaluateLifestyles(
        session: ActiveSessionState,
        progression: CharacterProgressionEntity,
        joinedOrgIds: Set<String>,
        discoveredLocationCount: Int
    ): List<LifestyleMilestone> {
        return listOf(
            LifestyleMilestone(
                id = "path_loyal_pillar",
                title = "Loyal Village Shinobi",
                pathName = "Village Service",
                description = "Earn Chunin+ rank, 5+ completed missions, and +15 Village Reputation without defecting.",
                achieved = !session.isRogue && session.rank.tier >= NinjaRank.CHUNIN.tier &&
                    progression.completedMissionsCount >= 5 && session.villageReputation >= 15
            ),
            LifestyleMilestone(
                id = "path_anbu",
                title = "Shadow of the Kage (ANBU)",
                pathName = "Covert Operative",
                description = "Be inducted into ANBU Black Ops.",
                achieved = "org_anbu" in joinedOrgIds || session.rank == NinjaRank.ANBU
            ),
            LifestyleMilestone(
                id = "path_medic",
                title = "Lifeline Combat Medic",
                pathName = "Medical Ninja",
                description = "Join the Village Medical Division and reach Medical Ninjutsu 20+.",
                achieved = "org_medical_division" in joinedOrgIds && progression.medicalNinjutsu >= 20
            ),
            LifestyleMilestone(
                id = "path_wanderer",
                title = "Wandering Shinobi",
                pathName = "Explorer",
                description = "Discover 8 or more territories across the Five Great Nations.",
                achieved = discoveredLocationCount >= 8
            ),
            LifestyleMilestone(
                id = "path_rogue",
                title = "Infamous Bingo-Book Rogue",
                pathName = "Rogue Ninja",
                description = "Defect from village service and reach a bounty of 1,000+ Ryō.",
                achieved = session.isRogue && session.bountyRyo >= 1_000L
            ),
            LifestyleMilestone(
                id = "path_criminal_org",
                title = "Shadow Syndicate Operative",
                pathName = "Criminal Organization",
                description = "Join either Akatsuki or the Ash-Vow Syndicate as a Rogue Ninja.",
                achieved = "org_akatsuki" in joinedOrgIds || "org_ash_vow" in joinedOrgIds
            ),
            LifestyleMilestone(
                id = "path_bloodline_paragon",
                title = "Awakened Lineage Paragon",
                pathName = "Clan & Bloodline",
                description = "Awaken a dormant bloodline or reach Level 20+ as an independent shinobi.",
                achieved = session.bloodlineStatus == BloodlineStatus.AWAKENED ||
                    session.bloodlineStatus == BloodlineStatus.MASTERED ||
                    (session.bloodlineId == null && session.level >= 20)
            ),
            LifestyleMilestone(
                id = "path_legendary_kage",
                title = "Legendary Shinobi / Kage",
                pathName = "Supreme Legend",
                description = "Reach Elite Jonin or Kage rank at Level 35+.",
                achieved = session.rank.tier >= NinjaRank.ELITE_JONIN.tier && session.level >= 35
            )
        )
    }

    fun currentEpithet(milestones: List<LifestyleMilestone>, session: ActiveSessionState): String {
        val earned = milestones.filter { it.achieved }
        return earned.lastOrNull()?.title
            ?: if (session.isRogue) "Wandering Missing-Nin" else "${session.rank.displayName} of ${session.villageName}"
    }
}
