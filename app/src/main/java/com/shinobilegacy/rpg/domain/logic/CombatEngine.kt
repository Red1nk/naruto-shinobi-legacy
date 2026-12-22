package com.shinobilegacy.rpg.domain.logic

import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CombatActionType
import com.shinobilegacy.rpg.domain.model.CombatBattleState
import com.shinobilegacy.rpg.domain.model.CombatEncounterPreset
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.CombatTerrain
import com.shinobilegacy.rpg.domain.model.CombatantState
import com.shinobilegacy.rpg.domain.model.EnemyAiArchetype
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
import com.shinobilegacy.rpg.domain.model.JutsuEffectType
import com.shinobilegacy.rpg.domain.model.JutsuRange
import com.shinobilegacy.rpg.domain.model.NinjaRank
import kotlin.math.roundToInt
import kotlin.random.Random

object CombatEngine {

    fun defaultEncounters(): List<CombatEncounterPreset> = listOf(
        CombatEncounterPreset(
            id = "spar_academy_rival",
            title = "Academy Sparring Match (Non-Lethal)",
            enemyName = "Rival Student Kenta",
            enemyRank = NinjaRank.ACADEMY_STUDENT,
            enemyLevel = 2,
            isLethal = false,
            terrain = CombatTerrain.TRAINING_GROUND,
            archetype = EnemyAiArchetype.BALANCED_SPARRER,
            element = ChakraElement.WIND,
            maxHealth = 95,
            maxChakra = 70,
            maxStamina = 90,
            attackStat = 11,
            speedStat = 11,
            defenseStat = 10,
            intelligenceStat = 10,
            xpReward = 65L,
            ryoReward = 45L,
            enemyJutsuIds = listOf("taijutsu_leaf_whirlwind", "weapon_shuriken_barrage"),
            description = "Controlled village spar. Defeat causes minor fatigue/bruises rather than permanent death."
        ),
        CombatEncounterPreset(
            id = "border_bandit_scout",
            title = "Border Bandit Ambush (Lethal)",
            enemyName = "Iron-Road Bandit",
            enemyRank = NinjaRank.GENIN,
            enemyLevel = 4,
            isLethal = true,
            terrain = CombatTerrain.FOREST_CANOPY,
            archetype = EnemyAiArchetype.AGGRESSIVE_STRIKER,
            element = ChakraElement.EARTH,
            maxHealth = 125,
            maxChakra = 75,
            maxStamina = 110,
            attackStat = 14,
            speedStat = 12,
            defenseStat = 12,
            intelligenceStat = 10,
            xpReward = 110L,
            ryoReward = 120L,
            enemyJutsuIds = listOf("taijutsu_leaf_whirlwind", "weapon_shuriken_barrage", "earth_mud_wall"),
            description = "Hostile bandit lurking in the forest canopy. Real combat—retreat if overwhelmed."
        ),
        CombatEncounterPreset(
            id = "rogue_genin_mist",
            title = "Rogue Genin Skirmish (Lethal)",
            enemyName = "Missing-Nin Renzo",
            enemyRank = NinjaRank.GENIN,
            enemyLevel = 7,
            isLethal = true,
            terrain = CombatTerrain.MIST_RIVER,
            archetype = EnemyAiArchetype.ELEMENTAL_TACTICIAN,
            element = ChakraElement.WATER,
            maxHealth = 165,
            maxChakra = 120,
            maxStamina = 130,
            attackStat = 18,
            speedStat = 16,
            defenseStat = 14,
            intelligenceStat = 15,
            xpReward = 190L,
            ryoReward = 240L,
            enemyJutsuIds = listOf("water_bullet", "genjutsu_demonic_fog", "weapon_shuriken_barrage"),
            description = "A wanted rogue Genin who exploits the misty riverbank to boost Water techniques."
        ),
        CombatEncounterPreset(
            id = "missing_nin_chunin",
            title = "Missing-Nin Chunin Duel (High Risk — Lethal)",
            enemyName = "Kuroi the Ash-Blade",
            enemyRank = NinjaRank.CHUNIN,
            enemyLevel = 15,
            isLethal = true,
            terrain = CombatTerrain.NARROW_CANYON,
            archetype = EnemyAiArchetype.GENJUTSU_SPECIALIST,
            element = ChakraElement.FIRE,
            maxHealth = 260,
            maxChakra = 190,
            maxStamina = 195,
            attackStat = 28,
            speedStat = 25,
            defenseStat = 22,
            intelligenceStat = 26,
            xpReward = 420L,
            ryoReward = 550L,
            enemyJutsuIds = listOf("fire_great_fireball", "genjutsu_demonic_fog", "fuinjutsu_chakra_suppress"),
            description = "Experienced rogue Chunin fighting in a narrow canyon where dodging is restricted."
        ),
        CombatEncounterPreset(
            id = "veteran_jonin_encounter",
            title = "Veteran Jonin Confrontation (Extreme Risk — Lethal)",
            enemyName = "Bounty Hunter Raiga",
            enemyRank = NinjaRank.JONIN,
            enemyLevel = 32,
            isLethal = true,
            terrain = CombatTerrain.SCORCHED_RIDGE,
            archetype = EnemyAiArchetype.ELITE_JONIN,
            element = ChakraElement.LIGHTNING,
            maxHealth = 480,
            maxChakra = 360,
            maxStamina = 340,
            attackStat = 48,
            speedStat = 46,
            defenseStat = 40,
            intelligenceStat = 44,
            xpReward = 1200L,
            ryoReward = 1800L,
            enemyJutsuIds = listOf("lightning_spark_rush", "fire_great_fireball", "genjutsu_demonic_fog", "medical_mystical_palm"),
            description = "Seasoned Jonin-class adversary. Low-rank shinobi should escape immediately rather than throw their life away."
        )
    )

    fun checkJutsuLearnEligibility(
        jutsu: JutsuDefinition,
        character: CharacterEntity,
        progression: CharacterProgressionEntity
    ): List<String> {
        val unmet = mutableListOf<String>()
        if (character.level < jutsu.minLevel) {
            unmet += "Requires Level ${jutsu.minLevel}+ (currently ${character.level})"
        }
        val statVal = readStatValue(progression, jutsu.requiredStatName)
        if (statVal < jutsu.requiredStatValue) {
            unmet += "Requires ${jutsu.requiredStatName} ${jutsu.requiredStatValue}+ (currently $statVal)"
        }
        if (jutsu.requiredClanId != null && character.clanId != jutsu.requiredClanId) {
            unmet += "Restricted to ${jutsu.requiredClanId} clan members"
        }
        if (jutsu.requiredBloodlineId != null) {
            val hasAwakened = character.bloodlineId == jutsu.requiredBloodlineId &&
                (character.bloodlineStatus == BloodlineStatus.AWAKENED || character.bloodlineStatus == BloodlineStatus.MASTERED)
            if (!hasAwakened) {
                unmet += "Requires an AWAKENED ${jutsu.requiredBloodlineId} bloodline"
            }
        }
        if (jutsu.requiredElement != null) {
            val hasElement = progression.primaryElement == jutsu.requiredElement ||
                progression.secondaryElement == jutsu.requiredElement
            if (!hasElement) {
                unmet += "Requires ${jutsu.requiredElement.displayName} elemental affinity"
            }
        }
        if (character.ryo < jutsu.ryoCostToLearn) {
            unmet += "Requires ${jutsu.ryoCostToLearn} Ryō (currently ${character.ryo})"
        }
        return unmet
    }

    private fun readStatValue(p: CharacterProgressionEntity, statName: String): Int = when (statName) {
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
        else -> 0
    }

    fun startBattle(
        character: CharacterEntity,
        progression: CharacterProgressionEntity,
        encounter: CombatEncounterPreset,
        equipmentAttackBonus: Int = 0,
        equipmentDefenseBonus: Int = 0,
        equipmentSpeedBonus: Int = 0,
        initialBandages: Int = 2,
        initialSoldierPills: Int = 1,
        random: Random = Random.Default
    ): CombatBattleState {
        val playerAttack = (((progression.strength + progression.taijutsu + progression.ninjutsu) / 3) + equipmentAttackBonus).coerceAtLeast(8)
        val playerDefense = (((progression.endurance + progression.chakraControl) / 2) + equipmentDefenseBonus).coerceAtLeast(8)
        val player = CombatantState(
            name = "${character.firstName} ${character.surname}".trim(),
            rank = character.rank,
            level = character.level,
            element = progression.primaryElement,
            currentHealth = character.currentHealth.coerceAtLeast(1),
            maxHealth = character.maxHealth,
            currentChakra = character.currentChakra,
            maxChakra = character.maxChakra,
            currentStamina = character.currentStamina,
            maxStamina = character.maxStamina,
            attackPower = playerAttack,
            speed = (progression.speed + equipmentSpeedBonus).coerceAtLeast(5),
            defense = playerDefense,
            intelligence = progression.intelligence,
            perception = progression.perception
        )
        val enemy = CombatantState(
            name = encounter.enemyName,
            rank = encounter.enemyRank,
            level = encounter.enemyLevel,
            element = encounter.element,
            currentHealth = encounter.maxHealth,
            maxHealth = encounter.maxHealth,
            currentChakra = encounter.maxChakra,
            maxChakra = encounter.maxChakra,
            currentStamina = encounter.maxStamina,
            maxStamina = encounter.maxStamina,
            attackPower = encounter.attackStat,
            speed = encounter.speedStat,
            defense = encounter.defenseStat,
            intelligence = encounter.intelligenceStat,
            perception = encounter.intelligenceStat
        )
        val surpriseNote = if (player.speed > enemy.speed + 4 && random.nextDouble() < 0.45) {
            "Your sharp footing in ${encounter.terrain.displayName} gives you the opening read!"
        } else {
            "Battle joined at ${encounter.terrain.displayName}. ${encounter.terrain.tacticalNote}"
        }
        val lethalNote = if (encounter.isLethal) {
            "WARNING: Lethal combat—falling here results in Permanent Death. Retreat remains a valid strategic option."
        } else {
            "Non-lethal sparring rules active."
        }
        return CombatBattleState(
            encounter = encounter,
            turnNumber = 1,
            player = player,
            enemy = enemy,
            playerItems = mapOf(
                CombatFieldItem.BANDAGE to initialBandages.coerceAtLeast(0),
                CombatFieldItem.SOLDIER_PILL to initialSoldierPills.coerceAtLeast(0)
            ),
            logEntries = listOf(
                "--- ${encounter.title} ---",
                surpriseNote,
                lethalNote
            ),
            status = CombatOutcomeStatus.ONGOING
        )
    }

    fun executePlayerTurn(
        state: CombatBattleState,
        action: CombatActionType,
        selectedJutsu: JutsuDefinition? = null,
        selectedItem: CombatFieldItem? = null,
        enemyJutsuLookup: (String) -> JutsuDefinition?,
        random: Random = Random.Default
    ): CombatBattleState {
        if (state.status != CombatOutcomeStatus.ONGOING) return state

        val logs = mutableListOf("--- Turn ${state.turnNumber} ---")
        var player = tickCooldownsAndResetStances(state.player)
        var enemy = tickCooldownsAndResetStances(state.enemy)
        val items = state.playerItems.toMutableMap()

        // 1. Resolve Player Action
        if (player.isStunned) {
            logs += "You struggle to disrupt the genjutsu binding your senses, losing your opening!"
            player = player.copy(isStunned = false)
        } else {
            when (action) {
                CombatActionType.ESCAPE -> {
                    val baseChance = 0.55 + ((player.speed - enemy.speed) * 0.025) + (state.encounter.terrain.dodgeBonusPercent / 200.0)
                    val escapeChance = baseChance.coerceIn(0.20, 0.90)
                    if (random.nextDouble() < escapeChance) {
                        logs += "You hurl a smoke feint across ${state.encounter.terrain.displayName} and disengage cleanly!"
                        return state.copy(
                            player = player,
                            enemy = enemy,
                            logEntries = state.logEntries + logs,
                            status = CombatOutcomeStatus.ESCAPED
                        )
                    } else {
                        logs += "You attempt to break away, but ${enemy.name} cuts off your escape route in the ${state.encounter.terrain.displayName}!"
                    }
                }
                CombatActionType.DEFEND -> {
                    player = player.copy(
                        isDefending = true,
                        currentStamina = (player.currentStamina + 10).coerceAtMost(player.maxStamina)
                    )
                    logs += "You raise a tight shinobi guard, conserving stamina and bracing for impact."
                }
                CombatActionType.DODGE -> {
                    player = player.copy(
                        isDodging = true,
                        currentStamina = (player.currentStamina - 6).coerceAtLeast(0)
                    )
                    logs += "You shift your weight low, preparing to weave past ${enemy.name}'s next strike."
                }
                CombatActionType.COUNTER -> {
                    player = player.copy(
                        isCountering = true,
                        currentStamina = (player.currentStamina - 8).coerceAtLeast(0)
                    )
                    logs += "You poise a kunai at your hip, reading ${enemy.name}'s stance for a close-range counter."
                }
                CombatActionType.SUBSTITUTE -> {
                    val subCd = player.cooldowns["academy_substitution"] ?: 0
                    if (subCd > 0) {
                        logs += "Body Replacement is still on cooldown ($subCd turn(s))! You drop into a basic guard instead."
                        player = player.copy(isDefending = true)
                    } else if (player.currentChakra < 12 || player.currentStamina < 8) {
                        logs += "Not enough chakra or stamina to weave Body Replacement! You brace defensively."
                        player = player.copy(isDefending = true)
                    } else {
                        player = player.copy(
                            isSubstituted = true,
                            currentChakra = (player.currentChakra - 12).coerceAtLeast(0),
                            currentStamina = (player.currentStamina - 8).coerceAtLeast(0),
                            cooldowns = player.cooldowns + ("academy_substitution" to 3)
                        )
                        logs += "Your hands blur through the Ram seal—you prime a Body Replacement (Kawarimi) trap!"
                    }
                }
                CombatActionType.USE_ITEM -> {
                    val item = selectedItem ?: CombatFieldItem.BANDAGE
                    val qty = items[item] ?: 0
                    if (qty <= 0) {
                        logs += "You reach into your pouch for ${item.displayName}, but it's empty!"
                    } else {
                        items[item] = qty - 1
                        player = player.copy(
                            currentHealth = (player.currentHealth + item.hpRestore).coerceAtMost(player.maxHealth),
                            currentChakra = (player.currentChakra + item.chakraRestore).coerceAtMost(player.maxChakra),
                            currentStamina = (player.currentStamina + item.staminaRestore).coerceAtMost(player.maxStamina)
                        )
                        logs += "You quickly use ${item.displayName} (${item.description})."
                    }
                }
                CombatActionType.BASIC_ATTACK -> {
                    val (updatedAttacker, updatedDefender, msg) = resolveBasicAttack(
                        attacker = player,
                        defender = enemy,
                        terrain = state.encounter.terrain,
                        random = random
                    )
                    player = updatedAttacker
                    enemy = updatedDefender
                    logs += msg
                }
                CombatActionType.TAIJUTSU,
                CombatActionType.NINJUTSU,
                CombatActionType.GENJUTSU -> {
                    if (selectedJutsu == null) {
                        logs += "No technique selected—you launch a basic strike instead."
                        val (ua, ud, msg) = resolveBasicAttack(player, enemy, state.encounter.terrain, random)
                        player = ua; enemy = ud; logs += msg
                    } else {
                        val (ua, ud, msg) = resolveJutsu(
                            attacker = player,
                            defender = enemy,
                            jutsu = selectedJutsu,
                            terrain = state.encounter.terrain,
                            random = random
                        )
                        player = ua
                        enemy = ud
                        logs += msg
                    }
                }
            }
        }

        // Check player victory
        if (enemy.currentHealth <= 0) {
            logs += "${enemy.name} collapses! Victory is yours (+${state.encounter.xpReward} XP, +${state.encounter.ryoReward} Ryō)."
            return state.copy(
                turnNumber = state.turnNumber + 1,
                player = player,
                enemy = enemy.copy(currentHealth = 0),
                playerItems = items,
                logEntries = state.logEntries + logs,
                status = CombatOutcomeStatus.VICTORY
            )
        }

        // 2. Enemy Tactical AI Turn
        if (enemy.isStunned) {
            logs += "${enemy.name} is disoriented by your illusion and misses their chance to attack!"
            enemy = enemy.copy(isStunned = false)
        } else {
            val (updatedEnemy, updatedPlayer, aiLogs, enemyEscaped) = executeEnemyAiTurn(
                enemy = enemy,
                player = player,
                encounter = state.encounter,
                enemyJutsuLookup = enemyJutsuLookup,
                random = random
            )
            enemy = updatedEnemy
            player = updatedPlayer
            logs += aiLogs

            if (enemyEscaped) {
                return state.copy(
                    turnNumber = state.turnNumber + 1,
                    player = player,
                    enemy = enemy,
                    playerItems = items,
                    logEntries = state.logEntries + logs,
                    status = CombatOutcomeStatus.VICTORY
                )
            }
        }

        // Exhaustion status notices
        if (player.isChakraExhausted) {
            logs += "Chakra Exhaustion! Your reserves are dry—ninjutsu are unavailable and your guard is weakened."
        }
        if (player.isStaminaExhausted) {
            logs += "Stamina Exhaustion! Heavy breathing slows your footwork and strikes."
        }

        // Check player defeat
        val finalStatus = when {
            player.currentHealth <= 0 && state.encounter.isLethal -> {
                logs += "A fatal blow strikes true. Darkness closes in as your shinobi journey ends permanently..."
                CombatOutcomeStatus.DEFEATED_KILLED
            }
            player.currentHealth <= 0 -> {
                logs += "You drop to one knee as the instructor halts the sparring match."
                CombatOutcomeStatus.DEFEATED_SPARRING
            }
            else -> CombatOutcomeStatus.ONGOING
        }

        return state.copy(
            turnNumber = state.turnNumber + 1,
            player = player.copy(currentHealth = player.currentHealth.coerceAtLeast(0)),
            enemy = enemy.copy(currentHealth = enemy.currentHealth.coerceAtLeast(0)),
            playerItems = items,
            logEntries = state.logEntries + logs,
            status = finalStatus
        )
    }

    private fun tickCooldownsAndResetStances(c: CombatantState): CombatantState {
        val nextCooldowns = c.cooldowns.mapValues { (_, v) -> (v - 1).coerceAtLeast(0) }.filterValues { it > 0 }
        return c.copy(
            isDefending = false,
            isDodging = false,
            isCountering = false,
            isSubstituted = false,
            defenseBuffTurns = (c.defenseBuffTurns - 1).coerceAtLeast(0),
            evasionBuffTurns = (c.evasionBuffTurns - 1).coerceAtLeast(0),
            cooldowns = nextCooldowns
        )
    }

    private fun resolveBasicAttack(
        attacker: CombatantState,
        defender: CombatantState,
        terrain: CombatTerrain,
        random: Random
    ): Triple<CombatantState, CombatantState, String> {
        val nextAttacker = attacker.copy(currentStamina = (attacker.currentStamina - 6).coerceAtLeast(0))

        if (defender.isSubstituted) {
            val counterDmg = (defender.attackPower * 0.85).roundToInt().coerceAtLeast(8)
            val hurtAttacker = nextAttacker.copy(currentHealth = (nextAttacker.currentHealth - counterDmg).coerceAtLeast(0))
            return Triple(
                hurtAttacker,
                defender.copy(isSubstituted = false),
                "${attacker.name} strikes—only to cleave a wooden log! ${defender.name} reappears from behind with a swift counter for $counterDmg damage!"
            )
        }

        if (defender.isCountering) {
            val counterDmg = (defender.attackPower * 1.15).roundToInt().coerceAtLeast(10)
            val hurtAttacker = nextAttacker.copy(currentHealth = (nextAttacker.currentHealth - counterDmg).coerceAtLeast(0))
            return Triple(
                hurtAttacker,
                defender.copy(isCountering = false),
                "${attacker.name} lunges in, but ${defender.name} pivots cleanly and counters the strike for $counterDmg damage!"
            )
        }

        val dodgeChance = computeDodgeChance(defender, terrain)
        if (random.nextDouble() < dodgeChance) {
            return Triple(
                nextAttacker,
                defender,
                "${attacker.name} lashes out with a sharp combo, but ${defender.name} ducks beneath the arc in ${terrain.displayName}!"
            )
        }

        val exhaustionMult = if (attacker.isStaminaExhausted) 0.72f else 1.0f
        val crit = random.nextDouble() < (0.08 + attacker.perception * 0.004)
        val raw = ((12 + attacker.attackPower * 0.9 - defender.defense * 0.35) * exhaustionMult).coerceAtLeast(6.0)
        val afterGuard = applyDefensiveModifiers(raw, defender, crit)
        val nextDefender = defender.copy(currentHealth = (defender.currentHealth - afterGuard).coerceAtLeast(0))
        val critText = if (crit) " Critical hit!" else ""
        return Triple(
            nextAttacker,
            nextDefender,
            "${attacker.name} closes the distance and lands a crisp kunai-and-taijutsu exchange for $afterGuard damage.$critText"
        )
    }

    private fun resolveJutsu(
        attacker: CombatantState,
        defender: CombatantState,
        jutsu: JutsuDefinition,
        terrain: CombatTerrain,
        random: Random
    ): Triple<CombatantState, CombatantState, String> {
        val cd = attacker.cooldowns[jutsu.id] ?: 0
        if (cd > 0) {
            return Triple(attacker, defender, "${jutsu.name} is still on cooldown ($cd turn(s))!")
        }
        if (attacker.currentChakra < jutsu.chakraCost || attacker.currentStamina < jutsu.staminaCost) {
            return Triple(
                attacker,
                defender,
                "${attacker.name} attempts to weave ${jutsu.name}, but lacks the chakra or stamina to complete the hand signs!"
            )
        }

        var nextAttacker = attacker.copy(
            currentChakra = (attacker.currentChakra - jutsu.chakraCost).coerceAtLeast(0),
            currentStamina = (attacker.currentStamina - jutsu.staminaCost).coerceAtLeast(0),
            cooldowns = if (jutsu.cooldownTurns > 0) attacker.cooldowns + (jutsu.id to jutsu.cooldownTurns) else attacker.cooldowns
        )
        var nextDefender = defender

        return when (jutsu.effectType) {
            JutsuEffectType.HEAL -> {
                val heal = (jutsu.basePower + attacker.intelligence * 0.8).roundToInt()
                nextAttacker = nextAttacker.copy(
                    currentHealth = (nextAttacker.currentHealth + heal).coerceAtMost(nextAttacker.maxHealth)
                )
                Triple(
                    nextAttacker,
                    nextDefender,
                    "${attacker.name} channels glowing green chakra through ${jutsu.name}, restoring $heal Health."
                )
            }
            JutsuEffectType.DEFENSE_BUFF -> {
                nextAttacker = nextAttacker.copy(defenseBuffTurns = 3, isDefending = true)
                Triple(
                    nextAttacker,
                    nextDefender,
                    "${attacker.name} slams both palms down—${jutsu.name} fortifies their defense for 3 turns!"
                )
            }
            JutsuEffectType.EVASION_BUFF -> {
                nextAttacker = nextAttacker.copy(evasionBuffTurns = 2, isDodging = true)
                Triple(
                    nextAttacker,
                    nextDefender,
                    "${attacker.name} weaves ${jutsu.name}, scattering misleading afterimages across ${terrain.displayName}!"
                )
            }
            JutsuEffectType.STUN_GENJUTSU,
            JutsuEffectType.SEAL_CHAKRA,
            JutsuEffectType.DAMAGE -> {
                if (defender.isSubstituted) {
                    val counterDmg = (defender.attackPower * 0.75).roundToInt().coerceAtLeast(8)
                    nextAttacker = nextAttacker.copy(currentHealth = (nextAttacker.currentHealth - counterDmg).coerceAtLeast(0))
                    return Triple(
                        nextAttacker,
                        defender.copy(isSubstituted = false),
                        "${attacker.name} unleashes ${jutsu.name}—it blasts a decoy log! ${defender.name} flanks from the smoke for $counterDmg damage!"
                    )
                }

                if (defender.isCountering && jutsu.range == JutsuRange.CLOSE) {
                    val counterDmg = (defender.attackPower * 1.1).roundToInt().coerceAtLeast(10)
                    nextAttacker = nextAttacker.copy(currentHealth = (nextAttacker.currentHealth - counterDmg).coerceAtLeast(0))
                    return Triple(
                        nextAttacker,
                        defender.copy(isCountering = false),
                        "${attacker.name} rushes in with ${jutsu.name}, but ${defender.name} intercepts the close-range lunge for $counterDmg damage!"
                    )
                }

                val dodgeChance = computeDodgeChance(defender, terrain)
                if (random.nextDouble() < dodgeChance) {
                    return Triple(
                        nextAttacker,
                        nextDefender,
                        "${attacker.name} forms rapid hand signs and fires ${jutsu.name}, but ${defender.name} leaps clear across ${terrain.displayName}!"
                    )
                }

                val elemMult = if (jutsu.requiredElement != null && defender.element != null) {
                    jutsu.requiredElement.effectivenessMultiplierAgainst(defender.element)
                } else 1.0f
                val terrainMult = if (jutsu.requiredElement != null && terrain.boostedElement == jutsu.requiredElement) {
                    1.15f
                } else 1.0f
                val crit = random.nextDouble() < (0.10 + attacker.perception * 0.004)
                val baseRaw = (jutsu.basePower + attacker.attackPower * 0.85 - defender.defense * 0.30).coerceAtLeast(8.0)
                val damage = applyDefensiveModifiers(baseRaw * elemMult * terrainMult, defender, crit)

                nextDefender = nextDefender.copy(currentHealth = (nextDefender.currentHealth - damage).coerceAtLeast(0))

                val extraNotes = mutableListOf<String>()
                if (elemMult > 1.05f) extraNotes += "Elemental advantage!"
                if (elemMult < 0.95f) extraNotes += "Resisted by opposing element."
                if (terrainMult > 1.05f) extraNotes += "${terrain.displayName} amplified the chakra!"
                if (crit) extraNotes += "Critical strike!"

                if (jutsu.effectType == JutsuEffectType.STUN_GENJUTSU) {
                    val stunChance = (0.65 + (attacker.intelligence - defender.intelligence) * 0.02).coerceIn(0.25, 0.85)
                    if (random.nextDouble() < stunChance) {
                        nextDefender = nextDefender.copy(isStunned = true)
                        extraNotes += "${defender.name}'s senses are snared!"
                    } else {
                        extraNotes += "${defender.name} flared chakra to break the stun!"
                    }
                } else if (jutsu.effectType == JutsuEffectType.SEAL_CHAKRA) {
                    val drain = (18 + attacker.intelligence * 0.5).roundToInt()
                    nextDefender = nextDefender.copy(currentChakra = (nextDefender.currentChakra - drain).coerceAtLeast(0))
                    extraNotes += "Disrupted $drain Chakra!"
                }

                val suffix = if (extraNotes.isNotEmpty()) " ${extraNotes.joinToString(" ")}" else ""
                Triple(
                    nextAttacker,
                    nextDefender,
                    "${attacker.name} weaves hand signs—chakra surges around their hands as ${jutsu.name} connects for $damage damage!$suffix"
                )
            }
        }
    }

    private fun executeEnemyAiTurn(
        enemy: CombatantState,
        player: CombatantState,
        encounter: CombatEncounterPreset,
        enemyJutsuLookup: (String) -> JutsuDefinition?,
        random: Random
    ): Quadruple<CombatantState, CombatantState, List<String>, Boolean> {
        val hpRatio = enemy.currentHealth.toFloat() / enemy.maxHealth.toFloat()
        val availableJutsu = encounter.enemyJutsuIds.mapNotNull(enemyJutsuLookup).filter { j ->
            (enemy.cooldowns[j.id] ?: 0) == 0 &&
                enemy.currentChakra >= j.chakraCost &&
                enemy.currentStamina >= j.staminaCost
        }

        // Strategic retreat check for non-sparring non-elite enemies when critically wounded
        if (encounter.isLethal && encounter.archetype != EnemyAiArchetype.ELITE_JONIN && hpRatio < 0.18f && random.nextDouble() < 0.30) {
            return Quadruple(
                enemy,
                player,
                listOf("Bloodied and low on reserves, ${enemy.name} hurls a flash bomb and retreats into ${encounter.terrain.displayName}!"),
                true
            )
        }

        // Healing priority if enemy has medical ninjutsu and low HP
        val healJutsu = availableJutsu.firstOrNull { it.effectType == JutsuEffectType.HEAL }
        if (healJutsu != null && hpRatio < 0.45f) {
            val (ue, up, msg) = resolveJutsu(enemy, player, healJutsu, encounter.terrain, random)
            return Quadruple(ue, up, listOf(msg), false)
        }

        // If enemy is chakra-exhausted, prefer defend/basic attack
        if (enemy.isChakraExhausted) {
            val (ue, up, msg) = resolveBasicAttack(enemy, player, encounter.terrain, random)
            return Quadruple(ue, up, listOf("${enemy.name}'s chakra is spent—they press in with steel!", msg), false)
        }

        // Archetype-based tactical selection
        val chosenJutsu = when (encounter.archetype) {
            EnemyAiArchetype.GENJUTSU_SPECIALIST -> {
                availableJutsu.firstOrNull { it.effectType == JutsuEffectType.STUN_GENJUTSU || it.effectType == JutsuEffectType.SEAL_CHAKRA }
                    ?: availableJutsu.maxByOrNull { it.basePower }
            }
            EnemyAiArchetype.ELEMENTAL_TACTICIAN -> {
                availableJutsu.firstOrNull { j ->
                    j.requiredElement != null && player.element != null && j.requiredElement.strongAgainst() == player.element
                } ?: availableJutsu.maxByOrNull { it.basePower }
            }
            EnemyAiArchetype.ELITE_JONIN -> {
                if (player.isChakraExhausted || player.currentHealth < player.maxHealth * 0.4f) {
                    availableJutsu.maxByOrNull { it.basePower }
                } else {
                    availableJutsu.firstOrNull { it.effectType == JutsuEffectType.STUN_GENJUTSU }
                        ?: availableJutsu.maxByOrNull { it.basePower }
                }
            }
            EnemyAiArchetype.AGGRESSIVE_STRIKER -> {
                availableJutsu.filter { it.effectType == JutsuEffectType.DAMAGE }.maxByOrNull { it.basePower }
            }
            EnemyAiArchetype.BALANCED_SPARRER -> {
                if (random.nextDouble() < 0.55) availableJutsu.randomOrNull(random) else null
            }
        }

        return if (chosenJutsu != null && random.nextDouble() < 0.78) {
            val (ue, up, msg) = resolveJutsu(enemy, player, chosenJutsu, encounter.terrain, random)
            Quadruple(ue, up, listOf(msg), false)
        } else if (hpRatio < 0.35f && random.nextDouble() < 0.25) {
            Quadruple(
                enemy.copy(isDefending = true, currentStamina = (enemy.currentStamina + 10).coerceAtMost(enemy.maxStamina)),
                player,
                listOf("${enemy.name} drops into a defensive crouch, studying your breathing."),
                false
            )
        } else {
            val (ue, up, msg) = resolveBasicAttack(enemy, player, encounter.terrain, random)
            Quadruple(ue, up, listOf(msg), false)
        }
    }

    private fun computeDodgeChance(defender: CombatantState, terrain: CombatTerrain): Double {
        var base = 0.06 + (terrain.dodgeBonusPercent / 100.0)
        if (defender.isDodging) base += 0.38
        if (defender.evasionBuffTurns > 0) base += 0.16
        if (defender.isStaminaExhausted) base -= 0.12
        return base.coerceIn(0.03, 0.72)
    }

    private fun applyDefensiveModifiers(rawDamage: Double, defender: CombatantState, isCrit: Boolean): Int {
        var dmg = rawDamage
        if (isCrit) dmg *= 1.45
        if (defender.isDefending) dmg *= 0.52
        if (defender.defenseBuffTurns > 0) dmg *= 0.72
        if (defender.isChakraExhausted) dmg *= 1.15
        return dmg.roundToInt().coerceAtLeast(4)
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
