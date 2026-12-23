package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.WorldStateEntity
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CoreAttribute
import com.shinobilegacy.rpg.domain.model.InjurySeverity
import com.shinobilegacy.rpg.domain.model.MentorDefinition
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.RankRequirementStatus
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.TrainingSessionOutcome
import com.shinobilegacy.rpg.domain.model.TrainingType
import kotlin.math.roundToInt
import kotlin.random.Random

object ProgressionEngine {
    const val MAX_LEVEL = 100
    const val ATTRIBUTE_POINTS_PER_LEVEL = 2
    const val MAX_TRAINING_FATIGUE = 85
    const val DAILY_REST_COST_RYO = 10L
    const val MAX_TRAINING_ALLOWANCE = 6
    const val FIELD_DRILLS_EARNED = 2

    /**
     * Gradual RPG level curve from Level 1 to 100.
     * Level 1 -> 2: 195 XP, Level 2 -> 3: 270 XP, Level 10 -> 11: 1,590 XP, Level 50 -> 51: 27,390 XP.
     */
    fun xpRequiredForNextLevel(currentLevel: Int): Long {
        if (currentLevel >= MAX_LEVEL) return Long.MAX_VALUE
        val lvl = currentLevel.coerceAtLeast(1).toLong()
        return 140L + (lvl * 45L) + (lvl * lvl * 10L)
    }

    /**
     * Soft ceiling for solo/mentor training drills by Ninja Rank.
     * Level-up attribute points can always exceed this cap, encouraging real missions & rank exams.
     */
    fun trainingStatCapFor(rank: NinjaRank, hasMatchingMentor: Boolean): Int {
        val baseCap = when (rank) {
            NinjaRank.ACADEMY_STUDENT -> 18
            NinjaRank.GENIN -> 30
            NinjaRank.CHUNIN -> 48
            NinjaRank.SPECIAL_JONIN -> 60
            NinjaRank.JONIN -> 72
            NinjaRank.ANBU -> 76
            NinjaRank.ELITE_JONIN -> 88
            NinjaRank.KAGE -> 100
        }
        val mentorBonus = if (hasMatchingMentor) {
            if (rank == NinjaRank.ACADEMY_STUDENT) 4 else 8
        } else {
            0
        }
        return (baseCap + mentorBonus).coerceAtMost(100)
    }

    private fun rollTrainingGain(
        currentStat: Int,
        cap: Int,
        isMajor: Boolean,
        totalMult: Float,
        random: Random
    ): Int {
        if (currentStat >= cap) return 0
        val gain = when {
            currentStat < 18 -> {
                if (isMajor) {
                    if (totalMult >= 1.15f && currentStat + 2 <= cap) 2 else 1
                } else {
                    if (totalMult >= 0.70f || random.nextFloat() < 0.65f) 1 else 0
                }
            }
            currentStat < 35 -> {
                val chance = if (isMajor) (0.85f * totalMult).coerceIn(0.35f, 1.0f) else (0.45f * totalMult).coerceIn(0.15f, 0.85f)
                if (random.nextFloat() < chance) 1 else 0
            }
            else -> {
                val chance = if (isMajor) (0.55f * totalMult).coerceIn(0.20f, 0.90f) else (0.25f * totalMult).coerceIn(0.10f, 0.60f)
                if (random.nextFloat() < chance) 1 else 0
            }
        }
        return gain.coerceAtMost((cap - currentStat).coerceAtLeast(0))
    }

    fun calculateDerivedMaxHealth(baseHealth: Int, endurance: Int, level: Int): Int {
        return baseHealth + ((endurance - 10).coerceAtLeast(0) * 6) + ((level - 1) * 4)
    }

    fun calculateDerivedMaxChakra(baseChakra: Int, chakraControl: Int, intelligence: Int, level: Int): Int {
        val controlBonus = (chakraControl - 10).coerceAtLeast(0) * 5
        val intBonus = (intelligence - 10).coerceAtLeast(0) * 2
        return baseChakra + controlBonus + intBonus + ((level - 1) * 3)
    }

    fun calculateDerivedMaxStamina(baseStamina: Int, endurance: Int, strength: Int, level: Int): Int {
        val endBonus = (endurance - 10).coerceAtLeast(0) * 4
        val strBonus = (strength - 10).coerceAtLeast(0) * 3
        return baseStamina + endBonus + strBonus + ((level - 1) * 3)
    }

    /**
     * Deterministic primary elemental affinity based on worldSeed + characterId + clan tendencies.
     */
    fun determinePrimaryElement(clanId: String, seedHash: Long): ChakraElement {
        val preferred = when (clanId) {
            "uchiha", "sarutobi", "ikari" -> ChakraElement.FIRE
            "sabaku" -> ChakraElement.WIND
            "yotsuki", "hatake" -> ChakraElement.LIGHTNING
            "kamizuru" -> ChakraElement.EARTH
            "hozuki", "senju" -> ChakraElement.WATER
            else -> null
        }
        val roll = kotlin.math.abs(seedHash % 100L)
        if (preferred != null && roll < 65L) return preferred
        return ChakraElement.entries[(kotlin.math.abs(seedHash) % ChakraElement.entries.size).toInt()]
    }

    /**
     * Diminishing returns factor when repeating the exact same training type consecutively.
     */
    fun diminishingReturnMultiplier(consecutiveSameCount: Int): Float = when {
        consecutiveSameCount <= 1 -> 1.00f
        consecutiveSameCount == 2 -> 0.85f
        consecutiveSameCount == 3 -> 0.70f
        else -> 0.55f
    }

    /**
     * Advances in-game calendar by [days] (30 days/month, 12 months/year).
     * Returns updated WorldStateEntity and number of years aged.
     */
    fun advanceCalendar(world: WorldStateEntity, days: Int): Pair<WorldStateEntity, Int> {
        if (days <= 0) return world to 0
        var day = world.currentDay + days
        var month = world.currentMonth
        var year = world.currentYear
        var yearsPassed = 0
        while (day > 30) {
            day -= 30
            month += 1
            if (month > 12) {
                month = 1
                year += 1
                yearsPassed += 1
            }
        }
        val updated = world.copy(
            currentYear = year,
            currentMonth = month,
            currentDay = day,
            season = Season.fromMonth(month)
        )
        return updated to yearsPassed
    }

    fun applyExperience(
        character: CharacterEntity,
        progression: CharacterProgressionEntity,
        xpGained: Long
    ): Triple<CharacterEntity, CharacterProgressionEntity, Int> {
        var level = character.level
        var xp = character.experience + xpGained
        var levelsGained = 0
        while (level < MAX_LEVEL) {
            val needed = xpRequiredForNextLevel(level)
            if (xp >= needed) {
                xp -= needed
                level += 1
                levelsGained += 1
            } else {
                break
            }
        }
        val updatedProg = progression.copy(
            unspentAttributePoints = progression.unspentAttributePoints + (levelsGained * ATTRIBUTE_POINTS_PER_LEVEL)
        )
        val newMaxHp = (character.maxHealth + levelsGained * 5)
        val newMaxChakra = (character.maxChakra + levelsGained * 4)
        val newMaxStamina = (character.maxStamina + levelsGained * 4)
        val updatedChar = character.copy(
            level = level,
            experience = xp,
            maxHealth = newMaxHp,
            currentHealth = (character.currentHealth + levelsGained * 5).coerceAtMost(newMaxHp),
            maxChakra = newMaxChakra,
            currentChakra = (character.currentChakra + levelsGained * 4).coerceAtMost(newMaxChakra),
            maxStamina = newMaxStamina,
            currentStamina = (character.currentStamina + levelsGained * 4).coerceAtMost(newMaxStamina)
        )
        return Triple(updatedChar, updatedProg, levelsGained)
    }

    fun spendAttributePoint(
        character: CharacterEntity,
        progression: CharacterProgressionEntity,
        attribute: CoreAttribute
    ): Pair<CharacterEntity, CharacterProgressionEntity>? {
        if (progression.unspentAttributePoints <= 0) return null
        val updatedProg = when (attribute) {
            CoreAttribute.STRENGTH -> progression.copy(strength = progression.strength + 1)
            CoreAttribute.SPEED -> progression.copy(speed = progression.speed + 1)
            CoreAttribute.INTELLIGENCE -> progression.copy(intelligence = progression.intelligence + 1)
            CoreAttribute.PERCEPTION -> progression.copy(perception = progression.perception + 1)
            CoreAttribute.ENDURANCE -> progression.copy(endurance = progression.endurance + 1)
            CoreAttribute.DEXTERITY -> progression.copy(dexterity = progression.dexterity + 1)
            CoreAttribute.CHAKRA_CONTROL -> progression.copy(chakraControl = progression.chakraControl + 1)
        }.copy(unspentAttributePoints = progression.unspentAttributePoints - 1)

        var maxHp = character.maxHealth
        var maxChakra = character.maxChakra
        var maxStamina = character.maxStamina
        when (attribute) {
            CoreAttribute.ENDURANCE -> {
                maxHp += 6
                maxStamina += 4
            }
            CoreAttribute.CHAKRA_CONTROL -> maxChakra += 5
            CoreAttribute.INTELLIGENCE -> maxChakra += 2
            CoreAttribute.STRENGTH -> maxStamina += 3
            else -> Unit
        }
        val updatedChar = character.copy(
            maxHealth = maxHp,
            currentHealth = character.currentHealth.coerceAtMost(maxHp),
            maxChakra = maxChakra,
            currentChakra = character.currentChakra.coerceAtMost(maxChakra),
            maxStamina = maxStamina,
            currentStamina = character.currentStamina.coerceAtMost(maxStamina)
        )
        return updatedChar to updatedProg
    }

    fun executeTraining(
        character: CharacterEntity,
        progression: CharacterProgressionEntity,
        trainingType: TrainingType,
        activeMentor: MentorDefinition?,
        random: Random = Random.Default
    ): Triple<CharacterEntity, CharacterProgressionEntity, TrainingSessionOutcome> {
        val consecutive = if (progression.lastTrainingType == trainingType) {
            progression.consecutiveSameTrainingCount + 1
        } else {
            1
        }
        val drMult = if (trainingType == TrainingType.MEDITATION) 1.0f else diminishingReturnMultiplier(consecutive)
        val fatiguePenalty = when {
            progression.fatigue >= 80 -> 0.65f
            progression.fatigue >= 60 -> 0.85f
            else -> 1.00f
        }
        val mentorMatches = activeMentor != null && (
            activeMentor.trainingFocus == trainingType || trainingType == TrainingType.SPECIALIZED
        )
        val mentorMult = if (mentorMatches) 1.0f + (activeMentor!!.trainingBonusPercent / 100f) else 1.0f
        val intelligenceMult = 1.0f + ((progression.intelligence - 10).coerceAtLeast(0) * 0.01f).coerceAtMost(0.25f)
        val totalMult = drMult * fatiguePenalty * mentorMult * intelligenceMult

        val xpGained = (trainingType.baseXp * 0.60f * totalMult).roundToInt().coerceAtLeast(8).toLong()
        val statCap = trainingStatCapFor(character.rank, mentorMatches)

        fun gainMaj(cur: Int): Int = rollTrainingGain(cur, statCap, isMajor = true, totalMult = totalMult, random = random)
        fun gainMin(cur: Int): Int = rollTrainingGain(cur, statCap, isMajor = false, totalMult = totalMult, random = random)

        var p = progression
        var c = character
        val gains = mutableListOf<String>()

        fun recordGain(label: String, delta: Int) {
            if (delta > 0) gains += "$label +$delta"
        }

        when (trainingType) {
            TrainingType.PHYSICAL -> {
                val dStr = gainMin(p.strength)
                val dEnd = gainMaj(p.endurance)
                p = p.copy(strength = p.strength + dStr, endurance = p.endurance + dEnd)
                if (dEnd > 0 || dStr > 0) {
                    c = c.copy(maxHealth = c.maxHealth + 2, maxStamina = c.maxStamina + 2)
                    recordGain("Strength", dStr)
                    recordGain("Endurance", dEnd)
                    gains += "Max HP/Stamina +2"
                }
            }
            TrainingType.CHAKRA_CONTROL -> {
                val dCc = gainMaj(p.chakraControl)
                p = p.copy(chakraControl = p.chakraControl + dCc)
                if (dCc > 0) {
                    c = c.copy(maxChakra = c.maxChakra + 2)
                    recordGain("Chakra Control", dCc)
                    gains += "Max Chakra +2"
                }
            }
            TrainingType.NINJUTSU -> {
                val dNin = gainMaj(p.ninjutsu)
                val dCc = gainMin(p.chakraControl)
                p = p.copy(ninjutsu = p.ninjutsu + dNin, chakraControl = p.chakraControl + dCc)
                recordGain("Ninjutsu", dNin)
                recordGain("Chakra Control", dCc)
            }
            TrainingType.GENJUTSU -> {
                val dGen = gainMaj(p.genjutsu)
                val dInt = gainMin(p.intelligence)
                val dPer = gainMin(p.perception)
                p = p.copy(genjutsu = p.genjutsu + dGen, intelligence = p.intelligence + dInt, perception = p.perception + dPer)
                recordGain("Genjutsu", dGen)
                recordGain("Intelligence", dInt)
                recordGain("Perception", dPer)
            }
            TrainingType.TAIJUTSU -> {
                val dTai = gainMaj(p.taijutsu)
                val dSpd = gainMin(p.speed)
                val dStr = gainMin(p.strength)
                p = p.copy(taijutsu = p.taijutsu + dTai, speed = p.speed + dSpd, strength = p.strength + dStr)
                recordGain("Taijutsu", dTai)
                recordGain("Speed", dSpd)
                recordGain("Strength", dStr)
            }
            TrainingType.WEAPON -> {
                val dShur = gainMaj(p.shurikenjutsu)
                val dKen = gainMin(p.kenjutsu)
                val dDex = gainMin(p.dexterity)
                p = p.copy(kenjutsu = p.kenjutsu + dKen, shurikenjutsu = p.shurikenjutsu + dShur, dexterity = p.dexterity + dDex)
                recordGain("Shurikenjutsu", dShur)
                recordGain("Kenjutsu", dKen)
                recordGain("Dexterity", dDex)
            }
            TrainingType.MEDITATION -> {
                if (p.trainingAllowance > 0) {
                    val dCc = gainMin(p.chakraControl)
                    val dSen = gainMin(p.sensory)
                    p = p.copy(chakraControl = p.chakraControl + dCc, sensory = p.sensory + dSen)
                    recordGain("Chakra Control", dCc)
                    recordGain("Sensory", dSen)
                }
                c = c.copy(currentChakra = (c.currentChakra + 30).coerceAtMost(c.maxChakra))
                gains += "Chakra Restored"
            }
            TrainingType.SPARRING -> {
                val dTai = gainMaj(p.taijutsu)
                val dSpd = gainMin(p.speed)
                val dPer = gainMin(p.perception)
                p = p.copy(taijutsu = p.taijutsu + dTai, speed = p.speed + dSpd, perception = p.perception + dPer)
                recordGain("Taijutsu", dTai)
                recordGain("Speed", dSpd)
                recordGain("Perception", dPer)
            }
            TrainingType.CLAN -> {
                when (character.clanId) {
                    "uchiha" -> {
                        val dNin = gainMaj(p.ninjutsu)
                        val dShur = gainMin(p.shurikenjutsu)
                        p = p.copy(ninjutsu = p.ninjutsu + dNin, shurikenjutsu = p.shurikenjutsu + dShur)
                        recordGain("Ninjutsu", dNin)
                        recordGain("Shurikenjutsu", dShur)
                    }
                    "ikari" -> {
                        val dEnd = gainMaj(p.endurance)
                        val dNin = gainMin(p.ninjutsu)
                        p = p.copy(endurance = p.endurance + dEnd, ninjutsu = p.ninjutsu + dNin)
                        if (dEnd > 0) c = c.copy(maxHealth = c.maxHealth + 3)
                        recordGain("Endurance", dEnd)
                        recordGain("Ninjutsu", dNin)
                        if (dEnd > 0) gains += "Max HP +3"
                    }
                    "hyuga" -> {
                        val dTai = gainMaj(p.taijutsu)
                        val dCc = gainMin(p.chakraControl)
                        p = p.copy(taijutsu = p.taijutsu + dTai, chakraControl = p.chakraControl + dCc)
                        recordGain("Taijutsu", dTai)
                        recordGain("Chakra Control", dCc)
                    }
                    "uzumaki" -> {
                        val dFui = gainMaj(p.fuinjutsu)
                        val dEnd = gainMin(p.endurance)
                        p = p.copy(fuinjutsu = p.fuinjutsu + dFui, endurance = p.endurance + dEnd)
                        recordGain("Fūinjutsu", dFui)
                        recordGain("Endurance", dEnd)
                    }
                    "nara", "yamanaka" -> {
                        val dGen = gainMaj(p.genjutsu)
                        val dInt = gainMin(p.intelligence)
                        val dSen = gainMin(p.sensory)
                        p = p.copy(intelligence = p.intelligence + dInt, genjutsu = p.genjutsu + dGen, sensory = p.sensory + dSen)
                        recordGain("Genjutsu", dGen)
                        recordGain("Intelligence", dInt)
                        recordGain("Sensory", dSen)
                    }
                    "hatake", "hozuki" -> {
                        val dKen = gainMaj(p.kenjutsu)
                        val dSpd = gainMin(p.speed)
                        p = p.copy(kenjutsu = p.kenjutsu + dKen, speed = p.speed + dSpd)
                        recordGain("Kenjutsu", dKen)
                        recordGain("Speed", dSpd)
                    }
                    else -> {
                        val dNin = gainMin(p.ninjutsu)
                        val dTai = gainMin(p.taijutsu)
                        val dCc = gainMin(p.chakraControl)
                        p = p.copy(ninjutsu = p.ninjutsu + dNin, taijutsu = p.taijutsu + dTai, chakraControl = p.chakraControl + dCc)
                        recordGain("Ninjutsu", dNin)
                        recordGain("Taijutsu", dTai)
                        recordGain("Chakra Control", dCc)
                    }
                }
            }
            TrainingType.SPECIALIZED -> {
                when (activeMentor?.id) {
                    "mentor_hana_archivist" -> {
                        val dFui = gainMaj(p.fuinjutsu)
                        val dCc = gainMin(p.chakraControl)
                        p = p.copy(fuinjutsu = p.fuinjutsu + dFui, chakraControl = p.chakraControl + dCc)
                        recordGain("Fūinjutsu", dFui)
                        recordGain("Chakra Control", dCc)
                    }
                    "mentor_renji_medic" -> {
                        val dMed = gainMaj(p.medicalNinjutsu)
                        val dCc = gainMin(p.chakraControl)
                        p = p.copy(medicalNinjutsu = p.medicalNinjutsu + dMed, chakraControl = p.chakraControl + dCc)
                        recordGain("Medical Ninjutsu", dMed)
                        recordGain("Chakra Control", dCc)
                    }
                    "mentor_tetsuo_ikari" -> {
                        val dEnd = gainMaj(p.endurance)
                        val dNin = gainMin(p.ninjutsu)
                        p = p.copy(endurance = p.endurance + dEnd, ninjutsu = p.ninjutsu + dNin)
                        if (dEnd > 0) c = c.copy(maxHealth = c.maxHealth + 3)
                        recordGain("Endurance", dEnd)
                        recordGain("Ninjutsu", dNin)
                        if (dEnd > 0) gains += "Max HP +3"
                    }
                    else -> {
                        val dSen = gainMaj(p.sensory)
                        val dMed = gainMin(p.medicalNinjutsu)
                        val dFui = gainMin(p.fuinjutsu)
                        p = p.copy(sensory = p.sensory + dSen, medicalNinjutsu = p.medicalNinjutsu + dMed, fuinjutsu = p.fuinjutsu + dFui)
                        recordGain("Sensory", dSen)
                        recordGain("Medical", dMed)
                        recordGain("Fūinjutsu", dFui)
                    }
                }
            }
        }
        if (gains.isEmpty()) {
            gains += "Drills refined form (reached ${character.rank.displayName} solo cap of $statCap or needed deeper breakthrough)"
        }

        val newFatigue = (p.fatigue + trainingType.baseFatigueCost).coerceIn(0, 100)
        var newInjury = p.injurySeverity
        var newRecoveryDays = p.recoveryDaysRemaining
        var injuryOccurred: InjurySeverity? = null

        // Overtraining injury check
        if (trainingType != TrainingType.MEDITATION && newFatigue >= 75) {
            val riskChance = if (trainingType == TrainingType.SPARRING) 0.35 else 0.22
            if (random.nextDouble() < riskChance) {
                injuryOccurred = if (newFatigue >= 92) InjurySeverity.SERIOUS else InjurySeverity.MINOR
                newInjury = injuryOccurred
                newRecoveryDays = if (injuryOccurred == InjurySeverity.SERIOUS) 4 else 2
                c = c.copy(currentHealth = (c.currentHealth - if (injuryOccurred == InjurySeverity.SERIOUS) 25 else 12).coerceAtLeast(15))
            }
        }

        val updatedStamina = if (trainingType == TrainingType.MEDITATION) {
            (c.currentStamina + 20).coerceAtMost(c.maxStamina)
        } else {
            (c.currentStamina - trainingType.baseFatigueCost.coerceAtLeast(8)).coerceAtLeast(10)
        }

        val nextAllowance = if (trainingType == TrainingType.MEDITATION) {
            p.trainingAllowance
        } else {
            (p.trainingAllowance - 1).coerceAtLeast(0)
        }
        p = p.copy(
            fatigue = newFatigue,
            injurySeverity = newInjury,
            recoveryDaysRemaining = newRecoveryDays,
            mentorRelationship = if (mentorMatches) (p.mentorRelationship + 2).coerceAtMost(100) else p.mentorRelationship,
            totalTrainingSessions = p.totalTrainingSessions + 1,
            lastTrainingType = trainingType,
            consecutiveSameTrainingCount = consecutive,
            trainingAllowance = nextAllowance
        )
        c = c.copy(
            currentStamina = updatedStamina,
            currentActivity = "Completed ${trainingType.displayName}"
        )

        val (leveledChar, leveledProg, levelsGained) = applyExperience(c, p, xpGained)
        val narrative = buildString {
            append("Completed ${trainingType.displayName} (${trainingType.daysCost} day${if (trainingType.daysCost > 1) "s" else ""}). ")
            append("Gained $xpGained XP and ${gains.joinToString("; ")}.")
            if (mentorMatches) append(" ${activeMentor!!.name}'s guidance sharpened your technique.")
            if (drMult < 1.0f) append(" Diminishing returns (${(drMult * 100).roundToInt()}%)—mix up your drills.")
            if (levelsGained > 0) append(" Reached Level ${leveledChar.level} (+${levelsGained * ATTRIBUTE_POINTS_PER_LEVEL} Attribute Points)!")
            if (injuryOccurred != null) append(" Overtraining caused a ${injuryOccurred.displayName} ($newRecoveryDays days recovery needed).")
        }

        return Triple(
            leveledChar,
            leveledProg,
            TrainingSessionOutcome(
                trainingType = trainingType,
                daysElapsed = trainingType.daysCost,
                xpGained = xpGained,
                levelsGained = levelsGained,
                diminishingReturnPercent = (drMult * 100).roundToInt(),
                mentorBonusApplied = mentorMatches,
                statGainsSummary = gains.joinToString(", "),
                injuryOccurred = injuryOccurred,
                narrativeSummary = narrative
            )
        )
    }

    fun evaluateRankRoadmap(
        character: CharacterEntity,
        progression: CharacterProgressionEntity
    ): List<RankRequirementStatus> {
        val list = mutableListOf<RankRequirementStatus>()

        if (character.rank == NinjaRank.ACADEMY_STUDENT) {
            val unmet = mutableListOf<String>()
            if (character.level < 3) unmet += "Reach Level 3 (currently ${character.level})"
            if (progression.chakraControl < 14) unmet += "Chakra Control 14+ (currently ${progression.chakraControl})"
            if (progression.ninjutsu < 14) unmet += "Ninjutsu 14+ (currently ${progression.ninjutsu})"
            if (progression.taijutsu < 12) unmet += "Taijutsu 12+ (currently ${progression.taijutsu})"
            if (progression.totalTrainingSessions < 5) unmet += "Complete 5+ training sessions (currently ${progression.totalTrainingSessions})"
            if (progression.injurySeverity != InjurySeverity.NONE) unmet += "Recover from active injury first"
            list += RankRequirementStatus(
                targetRank = NinjaRank.GENIN,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty() && !character.isRogue,
                summary = "Pass the Academy Graduation Exam (Clone & Transformation mastery + physical evaluation).",
                unmetReasons = if (character.isRogue) unmet + "Not available to Rogue Ninja" else unmet
            )
        }

        if (character.rank.tier < NinjaRank.CHUNIN.tier) {
            val unmet = mutableListOf<String>()
            if (character.rank != NinjaRank.GENIN) unmet += "Hold Genin rank first"
            if (character.isRogue) unmet += "Village exams unavailable to Rogue Ninja"
            if (character.level < 8) unmet += "Reach Level 8 (currently ${character.level})"
            if (progression.completedMissionsCount < 5) unmet += "Complete 5+ missions (currently ${progression.completedMissionsCount})"
            if (character.villageReputation < 10) unmet += "Village Reputation 10+ (currently ${character.villageReputation})"
            list += RankRequirementStatus(
                targetRank = NinjaRank.CHUNIN,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty(),
                summary = "Pass the Chunin Exams by proving field reliability, tactical composure, and village standing.",
                unmetReasons = unmet
            )
        }

        if (character.rank.tier < NinjaRank.SPECIAL_JONIN.tier) {
            val bestSpec = maxOf(progression.medicalNinjutsu, progression.fuinjutsu, progression.sensory, progression.genjutsu, progression.kenjutsu)
            val unmet = mutableListOf<String>()
            if (character.rank != NinjaRank.CHUNIN) unmet += "Hold Chunin rank first"
            if (character.isRogue) unmet += "Village appointments unavailable to Rogue Ninja"
            if (character.level < 15) unmet += "Reach Level 15 (currently ${character.level})"
            if (progression.completedMissionsCount < 10) unmet += "Complete 10+ missions (currently ${progression.completedMissionsCount})"
            if (bestSpec < 35) unmet += "Reach 35+ in a specialized art (best: $bestSpec)"
            list += RankRequirementStatus(
                targetRank = NinjaRank.SPECIAL_JONIN,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty(),
                summary = "Earn Jonin-level recognition in a specialized discipline (Medical, Fūinjutsu, Sensory, Genjutsu, or Kenjutsu).",
                unmetReasons = unmet
            )
        }

        if (character.rank.tier < NinjaRank.JONIN.tier) {
            val unmet = mutableListOf<String>()
            if (character.rank.tier < NinjaRank.CHUNIN.tier) unmet += "Hold Chunin or Special Jonin rank"
            if (character.isRogue) unmet += "Village appointments unavailable to Rogue Ninja"
            if (character.level < 22) unmet += "Reach Level 22 (currently ${character.level})"
            if (progression.completedMissionsCount < 16) unmet += "Complete 16+ missions (currently ${progression.completedMissionsCount})"
            if (progression.primaryElement == null || progression.secondaryElement == null) unmet += "Master 2 elemental chakra natures"
            if (character.villageReputation < 30) unmet += "Village Reputation 30+ (currently ${character.villageReputation})"
            list += RankRequirementStatus(
                targetRank = NinjaRank.JONIN,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty(),
                summary = "Command-grade shinobi mastering two elemental natures with Kage & Council recommendation.",
                unmetReasons = unmet
            )
        }

        list += RankRequirementStatus(
            targetRank = NinjaRank.ANBU,
            isSeparateAssignment = true,
            isEligibleNow = false,
            summary = "Separate covert division under the Kage—join via World & Factions -> Organizations once eligible.",
            unmetReasons = listOf("Separate organizational division (join via World & Factions).")
        )

        if (character.rank.tier < NinjaRank.ELITE_JONIN.tier) {
            val unmet = mutableListOf<String>()
            if (character.rank.tier < NinjaRank.JONIN.tier) unmet += "Hold Jonin or ANBU standing"
            if (character.isRogue) unmet += "Unavailable to Rogue Ninja"
            if (character.level < 35) unmet += "Reach Level 35 (currently ${character.level})"
            if (progression.completedMissionsCount < 25) unmet += "Complete 25+ missions (currently ${progression.completedMissionsCount})"
            if (character.villageReputation < 55) unmet += "Village Reputation 55+ (currently ${character.villageReputation})"
            list += RankRequirementStatus(
                targetRank = NinjaRank.ELITE_JONIN,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty(),
                summary = "Renowned across the Five Great Nations for decisive leadership and veteran mastery.",
                unmetReasons = unmet
            )
        }

        if (character.rank.tier < NinjaRank.KAGE.tier) {
            val unmet = mutableListOf<String>()
            if (character.rank != NinjaRank.ELITE_JONIN) unmet += "Hold Elite Jonin standing first"
            if (character.isRogue) unmet += "Unavailable to Rogue Ninja"
            if (character.level < 50) unmet += "Reach Level 50 (currently ${character.level})"
            if (progression.completedMissionsCount < 35) unmet += "Complete 35+ missions (currently ${progression.completedMissionsCount})"
            if (character.villageReputation < 80) unmet += "Village Reputation 80+ (currently ${character.villageReputation})"
            list += RankRequirementStatus(
                targetRank = NinjaRank.KAGE,
                isSeparateAssignment = false,
                isEligibleNow = unmet.isEmpty(),
                summary = "Supreme protector of your Hidden Village, appointed by the Feudal Lord and Village Council.",
                unmetReasons = unmet
            )
        }
        return list
    }
}
