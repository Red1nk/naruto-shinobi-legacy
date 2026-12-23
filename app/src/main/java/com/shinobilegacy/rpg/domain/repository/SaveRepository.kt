package com.shinobilegacy.rpg.domain.repository

import androidx.room.withTransaction
import com.shinobilegacy.rpg.data.backup.BackupRestoreResult
import com.shinobilegacy.rpg.data.backup.SaveBackupManager
import com.shinobilegacy.rpg.data.content.ContentAssetLoader
import com.shinobilegacy.rpg.data.local.ShinobiDatabase
import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterOrganizationEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.data.local.entity.DiscoveredLocationEntity
import com.shinobilegacy.rpg.data.local.entity.FamilyMemberEntity
import com.shinobilegacy.rpg.data.local.entity.InventoryItemEntity
import com.shinobilegacy.rpg.data.local.entity.JournalEntryEntity
import com.shinobilegacy.rpg.data.local.entity.KnownJutsuEntity
import com.shinobilegacy.rpg.data.local.entity.MissionRecordEntity
import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import com.shinobilegacy.rpg.data.local.entity.SaveSlotEntity
import com.shinobilegacy.rpg.data.local.entity.VillageStateEntity
import com.shinobilegacy.rpg.data.local.entity.WorldEventRecordEntity
import com.shinobilegacy.rpg.data.local.entity.WorldStateEntity
import com.shinobilegacy.rpg.domain.logic.CharacterCreationEngine
import com.shinobilegacy.rpg.domain.logic.CombatEngine
import com.shinobilegacy.rpg.domain.logic.EconomyEngine
import com.shinobilegacy.rpg.domain.logic.LegacyEngine
import com.shinobilegacy.rpg.domain.logic.MissionEngine
import com.shinobilegacy.rpg.domain.logic.NpcEngine
import com.shinobilegacy.rpg.domain.logic.ProgressionEngine
import com.shinobilegacy.rpg.domain.logic.TravelEngine
import com.shinobilegacy.rpg.domain.logic.WorldSimulationEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.BackgroundDefinition
import com.shinobilegacy.rpg.domain.model.BackupFileSummary
import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.CharacterCreationRequest
import com.shinobilegacy.rpg.domain.model.ClanDefinition
import com.shinobilegacy.rpg.domain.model.CombatBattleState
import com.shinobilegacy.rpg.domain.model.CombatEncounterPreset
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.CoreAttribute
import com.shinobilegacy.rpg.domain.model.CraftingRecipeDefinition
import com.shinobilegacy.rpg.domain.model.FamilyRelation
import com.shinobilegacy.rpg.domain.model.InjurySeverity
import com.shinobilegacy.rpg.domain.model.ItemDefinition
import com.shinobilegacy.rpg.domain.model.JournalBackupItem
import com.shinobilegacy.rpg.domain.model.JournalCategory
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
import com.shinobilegacy.rpg.domain.model.MentorDefinition
import com.shinobilegacy.rpg.domain.model.MissionDecisionChoice
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.MissionPreludeChoice
import com.shinobilegacy.rpg.domain.model.MissionResolutionResult
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.NpcDefinition
import com.shinobilegacy.rpg.domain.model.NpcInteractionOutcome
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import com.shinobilegacy.rpg.domain.model.OrganizationDefinition
import com.shinobilegacy.rpg.domain.model.RankRequirementStatus
import com.shinobilegacy.rpg.domain.model.SaveBackupPayload
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus
import com.shinobilegacy.rpg.domain.model.SaveSlotSummary
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.StartingVillageOption
import com.shinobilegacy.rpg.domain.model.SuccessorMode
import com.shinobilegacy.rpg.domain.model.TrainingSessionOutcome
import com.shinobilegacy.rpg.domain.model.TrainingType
import com.shinobilegacy.rpg.domain.model.TravelOrExploreOutcome
import com.shinobilegacy.rpg.domain.model.TravelPreview
import com.shinobilegacy.rpg.domain.model.WorldCalendar
import com.shinobilegacy.rpg.domain.model.WorldEventCategory
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.random.Random

sealed class OperationResult<out T> {
    data class Success<T>(val value: T) : OperationResult<T>()
    data class Failure(val message: String) : OperationResult<Nothing>()
}

class SaveRepository(
    private val database: ShinobiDatabase,
    private val contentLoader: ContentAssetLoader,
    private val backupManager: SaveBackupManager
) {
    private val saveSlotDao = database.saveSlotDao()
    private val worldStateDao = database.worldStateDao()
    private val characterDao = database.characterDao()
    private val progressionDao = database.characterProgressionDao()
    private val knownJutsuDao = database.knownJutsuDao()
    private val discoveredLocationDao = database.discoveredLocationDao()
    private val missionRecordDao = database.missionRecordDao()
    private val npcDao = database.npcDao()
    private val worldSimDao = database.worldSimulationDao()
    private val familyDao = database.familyDao()
    private val inventoryDao = database.inventoryDao()
    private val deathRecordDao = database.deathRecordDao()
    private val journalDao = database.journalDao()

    fun getStartingVillages(): List<StartingVillageOption> = contentLoader.loadWorldManifest().startingVillages
    fun getClans(): List<ClanDefinition> = contentLoader.loadClans()
    fun findClanById(clanId: String): ClanDefinition? = contentLoader.findClanById(clanId)
    fun getBloodlines(): List<BloodlineDefinition> = contentLoader.loadBloodlines()
    fun findBloodlineById(bloodlineId: String?): BloodlineDefinition? = contentLoader.findBloodlineById(bloodlineId)
    fun getBackgrounds(): List<BackgroundDefinition> = contentLoader.loadBackgrounds()
    fun findBackgroundById(backgroundId: String): BackgroundDefinition? = contentLoader.findBackgroundById(backgroundId)
    fun getMentors(): List<MentorDefinition> = contentLoader.loadMentors()
    fun getMentorsForVillage(villageId: String): List<MentorDefinition> =
        contentLoader.loadMentors().filter { it.villageId == villageId }
    fun findMentorById(mentorId: String?): MentorDefinition? = contentLoader.findMentorById(mentorId)
    fun getAllJutsu(): List<JutsuDefinition> = contentLoader.loadJutsu()
    fun findJutsuById(jutsuId: String): JutsuDefinition? = contentLoader.findJutsuById(jutsuId)
    fun getAllWorldLocations(): List<WorldLocationDefinition> = contentLoader.loadWorldLocations()
    fun findWorldLocationById(locationId: String): WorldLocationDefinition? = contentLoader.findLocationById(locationId)
    fun getAuthoredMissions(): List<MissionDefinition> = contentLoader.loadMissions()
    fun getAllNpcs(): List<NpcDefinition> = contentLoader.loadNpcs()
    fun findNpcById(npcId: String): NpcDefinition? = contentLoader.findNpcById(npcId)
    fun getAllOrganizations(): List<OrganizationDefinition> = contentLoader.loadOrganizations()
    fun getAllItems(): List<ItemDefinition> = contentLoader.loadItems()
    fun findItemById(itemId: String): ItemDefinition? = contentLoader.findItemById(itemId)
    fun getAllRecipes(): List<CraftingRecipeDefinition> = contentLoader.loadRecipes()

    fun observeInventory(characterId: String): Flow<List<InventoryItemEntity>> =
        inventoryDao.observeForCharacter(characterId)

    fun observeVillageStates(worldStateId: String): Flow<List<VillageStateEntity>> =
        worldSimDao.observeVillages(worldStateId)

    fun observeWorldEvents(worldStateId: String): Flow<List<WorldEventRecordEntity>> =
        worldSimDao.observeEvents(worldStateId)

    fun observeCharacterOrganizations(characterId: String): Flow<List<CharacterOrganizationEntity>> =
        worldSimDao.observeOrganizations(characterId)

    fun observeFamilyForWorld(worldStateId: String): Flow<List<FamilyMemberEntity>> =
        familyDao.observeForWorld(worldStateId)

    suspend fun getChildrenForCharacter(characterId: String): List<FamilyMemberEntity> = withContext(Dispatchers.IO) {
        familyDao.getForCharacter(characterId).filter { it.relation == FamilyRelation.CHILD }
    }

    fun observeMissionRecords(characterId: String): Flow<List<MissionRecordEntity>> =
        missionRecordDao.observeForCharacter(characterId)

    fun observeNpcStates(worldStateId: String): Flow<List<NpcStateEntity>> =
        npcDao.observeStatesForWorld(worldStateId)

    fun observeNpcState(worldStateId: String, npcId: String): Flow<NpcStateEntity?> =
        npcDao.observeState(worldStateId, npcId)

    fun observeNpcMemories(worldStateId: String, npcId: String): Flow<List<NpcMemoryEntity>> =
        npcDao.observeMemories(worldStateId, npcId)

    fun observeDiscoveredLocationIds(worldStateId: String): Flow<Set<String>> =
        discoveredLocationDao.observeForWorld(worldStateId).combine(saveSlotDao.observeAllSlots()) { list, _ ->
            list.map { it.locationId }.toSet()
        }

    fun observeProgression(characterId: String): Flow<CharacterProgressionEntity?> =
        progressionDao.observeByCharacterId(characterId)

    fun observeKnownJutsu(characterId: String): Flow<List<KnownJutsuEntity>> =
        knownJutsuDao.observeForCharacter(characterId)

    fun getBackupDirectoryPath(): String = backupManager.getBackupDirectoryPath()

    fun observeSaveSlotSummaries(): Flow<List<SaveSlotSummary>> {
        return combine(
            saveSlotDao.observeAllSlots(),
            characterDao.observeAll(),
            worldStateDao.observeAll()
        ) { slots, characters, worlds ->
            val charMap = characters.associateBy { it.characterId }
            val worldMap = worlds.associateBy { it.worldStateId }
            slots.mapNotNull { slot ->
                val character = charMap[slot.characterId] ?: return@mapNotNull null
                val world = worldMap[slot.worldStateId] ?: return@mapNotNull null
                val calendar = WorldCalendar(
                    year = world.currentYear,
                    month = world.currentMonth,
                    day = world.currentDay,
                    season = world.season
                )
                SaveSlotSummary(
                    slotId = slot.slotId,
                    slotName = slot.slotName,
                    worldStateId = slot.worldStateId,
                    characterId = slot.characterId,
                    characterFullName = "${character.firstName} ${character.surname}".trim(),
                    clanName = character.clanName,
                    villageName = character.villageName,
                    rank = character.rank,
                    level = character.level,
                    ageYears = character.ageYears,
                    inGameDate = calendar.formatted(),
                    status = slot.status,
                    deathSealed = slot.deathSealed,
                    lastSavedAtEpochMs = slot.lastSavedAtEpochMs
                )
            }
        }
    }

    fun observeActiveSession(slotId: String): Flow<ActiveSessionState?> {
        return combine(
            saveSlotDao.observeById(slotId),
            characterDao.observeAll(),
            worldStateDao.observeAll()
        ) { slot, characters, worlds ->
            if (slot == null) return@combine null
            val character = characters.firstOrNull { it.characterId == slot.characterId } ?: return@combine null
            val world = worlds.firstOrNull { it.worldStateId == slot.worldStateId } ?: return@combine null
            ActiveSessionState(
                slotId = slot.slotId,
                worldStateId = world.worldStateId,
                worldSeed = world.worldSeed,
                timelineName = world.timelineName,
                calendar = WorldCalendar(
                    year = world.currentYear,
                    month = world.currentMonth,
                    day = world.currentDay,
                    season = world.season
                ),
                generationNumber = world.generationNumber,
                characterId = character.characterId,
                firstName = character.firstName,
                surname = character.surname,
                gender = character.gender,
                appearanceDescription = character.appearanceDescription,
                personality = character.personality,
                birthplace = character.birthplace,
                clanId = character.clanId,
                clanName = character.clanName,
                isCustomClan = character.isCustomClan,
                customClanTradition = character.customClanTradition,
                backgroundId = character.backgroundId,
                backgroundName = character.backgroundName,
                familyHistory = character.familyHistory,
                bloodlineId = character.bloodlineId,
                bloodlineStatus = character.bloodlineStatus,
                villageId = character.villageId,
                villageName = character.villageName,
                villageReputation = character.villageReputation,
                currentLocationId = character.currentLocationId,
                currentLocation = character.currentLocation,
                isRogue = character.isRogue,
                bountyRyo = character.bountyRyo,
                wantedLevel = character.wantedLevel,
                ageYears = character.ageYears,
                rank = character.rank,
                level = character.level,
                experience = character.experience,
                currentHealth = character.currentHealth,
                maxHealth = character.maxHealth,
                currentChakra = character.currentChakra,
                maxChakra = character.maxChakra,
                currentStamina = character.currentStamina,
                maxStamina = character.maxStamina,
                ryo = character.ryo,
                isAlive = character.isAlive,
                currentActivity = character.currentActivity,
                lastSavedAtEpochMs = slot.lastSavedAtEpochMs
            )
        }
    }

    fun observeJournalForCharacter(characterId: String): Flow<List<JournalEntryEntity>> {
        return journalDao.observeForCharacter(characterId)
    }

    fun observeDeathRecords(): Flow<List<DeathRecordEntity>> = deathRecordDao.observeAll()

    suspend fun createCharacterSaveSlot(
        request: CharacterCreationRequest
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val validationError = CharacterCreationEngine.validate(request)
        if (validationError != null) {
            return@withContext OperationResult.Failure(validationError)
        }

        val computed = CharacterCreationEngine.computeStartingProfile(
            request = request,
            bloodlineLookup = { id -> contentLoader.findBloodlineById(id) }
        )
        val manifest = contentLoader.loadWorldManifest()
        val now = System.currentTimeMillis()
        val worldStateId = "world-${UUID.randomUUID()}"
        val characterId = "char-${UUID.randomUUID()}"
        val slotId = "slot-${UUID.randomUUID()}"
        val worldSeed = Random.nextLong(100_000L, 999_999_999L)
        val fullName = "${computed.firstName} ${computed.surname}".trim()
        val startCalendar = WorldCalendar(
            year = manifest.startingYear,
            month = 4,
            day = 1,
            season = Season.SPRING
        )

        val world = WorldStateEntity(
            worldStateId = worldStateId,
            worldSeed = worldSeed,
            timelineName = manifest.timelineName,
            currentYear = startCalendar.year,
            currentMonth = startCalendar.month,
            currentDay = startCalendar.day,
            season = startCalendar.season,
            generationNumber = 1,
            createdAtEpochMs = now
        )
        val character = CharacterEntity(
            characterId = characterId,
            worldStateId = worldStateId,
            firstName = computed.firstName,
            surname = computed.surname,
            gender = computed.gender,
            appearanceDescription = computed.appearanceDescription,
            personality = computed.personality,
            birthplace = computed.birthplace,
            clanId = computed.clanId,
            clanName = computed.clanName,
            isCustomClan = computed.isCustomClan,
            customClanTradition = computed.customClanTradition,
            backgroundId = computed.backgroundId,
            backgroundName = computed.backgroundName,
            familyHistory = computed.familyHistory,
            bloodlineId = computed.bloodlineId,
            bloodlineStatus = computed.bloodlineStatus,
            villageId = request.village.id,
            villageName = request.village.name,
            villageReputation = computed.villageReputation,
            currentLocationId = request.village.id,
            currentLocation = request.village.startingLocation,
            isRogue = false,
            bountyRyo = 0L,
            wantedLevel = 0,
            ageYears = computed.ageYears,
            rank = NinjaRank.ACADEMY_STUDENT,
            level = 1,
            experience = 0L,
            currentHealth = computed.maxHealth,
            maxHealth = computed.maxHealth,
            currentChakra = computed.maxChakra,
            maxChakra = computed.maxChakra,
            currentStamina = computed.maxStamina,
            maxStamina = computed.maxStamina,
            ryo = computed.startingRyo,
            isAlive = true,
            currentActivity = "Enrolled at ${request.village.startingLocation}"
        )
        val slot = SaveSlotEntity(
            slotId = slotId,
            slotName = "$fullName (${request.village.name})",
            worldStateId = worldStateId,
            characterId = characterId,
            status = SaveSlotStatus.ACTIVE,
            createdAtEpochMs = now,
            lastSavedAtEpochMs = now,
            schemaVersion = ShinobiDatabase.SCHEMA_VERSION,
            deathSealed = false
        )
        val openingJournal = JournalEntryEntity(
            entryId = "journal-${UUID.randomUUID()}",
            worldStateId = worldStateId,
            characterId = characterId,
            category = JournalCategory.CHRONICLE,
            title = "A New Shinobi Path Begins",
            body = computed.openingChronicleBody,
            inGameDate = startCalendar.formatted(),
            createdAtEpochMs = now
        )

        val initialProgression = buildInitialProgression(characterId, computed.clanId)

        database.withTransaction {
            worldStateDao.upsert(world)
            characterDao.upsert(character)
            progressionDao.upsert(initialProgression)
            knownJutsuDao.insertAll(
                listOf(
                    KnownJutsuEntity(characterId = characterId, jutsuId = "academy_clone", learnedAtEpochMs = now),
                    KnownJutsuEntity(characterId = characterId, jutsuId = "academy_substitution", learnedAtEpochMs = now)
                )
            )
            // Discover home village and its non-secret direct neighbors
            val homeLoc = contentLoader.findLocationById(request.village.id)
            val initialDiscoveries = buildList {
                add(DiscoveredLocationEntity(worldStateId, request.village.id, now))
                homeLoc?.connectedIds?.forEach { neighborId ->
                    val neighbor = contentLoader.findLocationById(neighborId)
                    if (neighbor != null && !neighbor.isSecret) {
                        add(DiscoveredLocationEntity(worldStateId, neighborId, now))
                    }
                }
            }
            discoveredLocationDao.insertAll(initialDiscoveries)
            val initialNpcs = contentLoader.loadNpcs().map { def ->
                NpcStateEntity(
                    worldStateId = worldStateId,
                    npcId = def.id,
                    ageYears = def.startingAge,
                    rank = def.startingRank
                )
            }
            npcDao.insertStates(initialNpcs)
            val initialVillages = WorldSimulationEngine.generateInitialVillageStates(worldStateId, worldSeed)
            worldSimDao.upsertVillages(initialVillages)
            inventoryDao.insertAll(starterInventory(characterId))
            saveSlotDao.upsert(slot)
            journalDao.insert(openingJournal)
        }
        OperationResult.Success(slotId)
    }

    private fun buildInitialProgression(characterId: String, clanId: String): CharacterProgressionEntity {
        val base = CharacterProgressionEntity(characterId = characterId)
        return when (clanId) {
            "uchiha" -> base.copy(ninjutsu = 12, shurikenjutsu = 11, perception = 11)
            "hyuga" -> base.copy(taijutsu = 12, chakraControl = 12, perception = 11)
            "uzumaki" -> base.copy(endurance = 12, fuinjutsu = 10, chakraControl = 11)
            "senju" -> base.copy(ninjutsu = 11, taijutsu = 11, endurance = 11)
            "nara" -> base.copy(intelligence = 13, genjutsu = 10, perception = 11)
            "akimichi" -> base.copy(strength = 12, endurance = 12, taijutsu = 11)
            "yamanaka" -> base.copy(perception = 12, genjutsu = 11, sensory = 10)
            "aburame" -> base.copy(intelligence = 11, perception = 12, sensory = 10)
            "inuzuka" -> base.copy(speed = 12, taijutsu = 11, perception = 11)
            "sarutobi" -> base.copy(ninjutsu = 11, strength = 11, chakraControl = 11)
            "hatake" -> base.copy(speed = 12, kenjutsu = 11, dexterity = 11)
            "hozuki" -> base.copy(ninjutsu = 11, kenjutsu = 10, speed = 11)
            "sabaku" -> base.copy(chakraControl = 12, ninjutsu = 11, endurance = 11)
            "yotsuki" -> base.copy(strength = 12, speed = 12, taijutsu = 11)
            "kamizuru" -> base.copy(endurance = 11, intelligence = 11, ninjutsu = 11)
            else -> base.copy(dexterity = 11, endurance = 11, chakraControl = 11)
        }
    }

    suspend fun evaluateRankRoadmap(slotId: String): List<RankRequirementStatus> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId) ?: return@withContext emptyList()
        val character = characterDao.getById(slot.characterId) ?: return@withContext emptyList()
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        ProgressionEngine.evaluateRankRoadmap(character, progression)
    }

    suspend fun spendAttributePoint(
        slotId: String,
        attribute: CoreAttribute
    ): OperationResult<Unit> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: return@withContext OperationResult.Failure("Progression record not found.")

        val result = ProgressionEngine.spendAttributePoint(character, progression, attribute)
            ?: return@withContext OperationResult.Failure("No unspent attribute points available.")

        val now = System.currentTimeMillis()
        database.withTransaction {
            characterDao.upsert(result.first)
            progressionDao.upsert(result.second)
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(Unit)
    }

    suspend fun performTraining(
        slotId: String,
        trainingType: TrainingType
    ): OperationResult<TrainingSessionOutcome> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (!character.isAlive) {
            return@withContext OperationResult.Failure("Deceased characters cannot train.")
        }
        if (progression.injurySeverity == InjurySeverity.SERIOUS && trainingType != TrainingType.MEDITATION) {
            return@withContext OperationResult.Failure(
                "You have a Serious Injury (${progression.recoveryDaysRemaining} recovery day(s) remaining). Rest or Meditate before resuming physical training."
            )
        }
        if (progression.fatigue >= ProgressionEngine.MAX_TRAINING_FATIGUE && trainingType != TrainingType.MEDITATION) {
            return@withContext OperationResult.Failure(
                "Too exhausted to train (${progression.fatigue}% Fatigue, max ${ProgressionEngine.MAX_TRAINING_FATIGUE}%). Rest or Meditate to recover."
            )
        }
        if (progression.trainingAllowance <= 0 && trainingType != TrainingType.MEDITATION) {
            return@withContext OperationResult.Failure(
                "Training drills depleted (0/${ProgressionEngine.MAX_TRAINING_ALLOWANCE}). Complete a Mission or Combat encounter to unlock +${ProgressionEngine.FIELD_DRILLS_EARNED} new drills!"
            )
        }
        val activeMentor = findMentorById(progression.activeMentorId)
        if (trainingType.requiresMentor && activeMentor == null) {
            return@withContext OperationResult.Failure(
                "Specialized Training requires an active Mentor. Visit the Mentors tab to request guidance."
            )
        }

        val (updatedCharBase, updatedProgBase, outcome) = ProgressionEngine.executeTraining(
            character = character,
            progression = progression,
            trainingType = trainingType,
            activeMentor = activeMentor
        )
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, outcome.daysElapsed)
        val agedChar = if (yearsPassed > 0) {
            updatedCharBase.copy(ageYears = updatedCharBase.ageYears + yearsPassed)
        } else {
            updatedCharBase
        }
        val healedProg = if (trainingType == TrainingType.MEDITATION && updatedProgBase.recoveryDaysRemaining > 0) {
            val remaining = (updatedProgBase.recoveryDaysRemaining - 1).coerceAtLeast(0)
            updatedProgBase.copy(
                recoveryDaysRemaining = remaining,
                injurySeverity = if (remaining == 0) InjurySeverity.NONE else updatedProgBase.injurySeverity
            )
        } else {
            updatedProgBase
        }

        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(
            updatedWorld.currentYear,
            updatedWorld.currentMonth,
            updatedWorld.currentDay,
            updatedWorld.season
        ).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(agedChar)
            progressionDao.upsert(healedProg)
            saveSlotDao.touchLastSaved(slotId, now)
            if (outcome.levelsGained > 0 || outcome.injuryOccurred != null || yearsPassed > 0) {
                journalDao.insert(
                    JournalEntryEntity(
                        entryId = "journal-${UUID.randomUUID()}",
                        worldStateId = world.worldStateId,
                        characterId = character.characterId,
                        category = JournalCategory.CHRONICLE,
                        title = when {
                            outcome.levelsGained > 0 -> "Reached Level ${agedChar.level}"
                            outcome.injuryOccurred != null -> "Training Injury Sustained"
                            else -> "Another Year Passes (Age ${agedChar.ageYears})"
                        },
                        body = outcome.narrativeSummary,
                        inGameDate = dateText,
                        createdAtEpochMs = now
                    )
                )
            }
        }
        OperationResult.Success(outcome)
    }

    suspend fun restAndRecover(slotId: String, days: Int = 1): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val lodgingCost = ProgressionEngine.DAILY_REST_COST_RYO * days
        val paidFullRest = character.ryo >= lodgingCost
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, days)
        val remainingRecovery = (progression.recoveryDaysRemaining - days).coerceAtLeast(0)
        val clearedInjury = progression.injurySeverity != InjurySeverity.NONE && remainingRecovery == 0
        val fatigueCleared = if (paidFullRest) 35 * days else 18 * days
        val updatedProg = progression.copy(
            fatigue = (progression.fatigue - fatigueCleared).coerceAtLeast(0),
            recoveryDaysRemaining = remainingRecovery,
            injurySeverity = if (remainingRecovery == 0) InjurySeverity.NONE else progression.injurySeverity,
            consecutiveSameTrainingCount = 0
        )
        val updatedChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            ryo = if (paidFullRest) (character.ryo - lodgingCost).coerceAtLeast(0L) else character.ryo,
            currentHealth = (character.currentHealth + (if (paidFullRest) 30 else 15) * days).coerceAtMost(character.maxHealth),
            currentChakra = if (paidFullRest) character.maxChakra else (character.currentChakra + (character.maxChakra * 0.5).toInt()).coerceAtMost(character.maxChakra),
            currentStamina = if (paidFullRest) character.maxStamina else (character.currentStamina + (character.maxStamina * 0.5).toInt()).coerceAtMost(character.maxStamina),
            currentActivity = if (paidFullRest) "Rested and recovered" else "Camped in basic barracks"
        )
        val now = System.currentTimeMillis()
        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(updatedChar)
            progressionDao.upsert(updatedProg)
            saveSlotDao.touchLastSaved(slotId, now)
        }
        val msg = buildString {
            if (paidFullRest) {
                append("Rested for $days day${if (days > 1) "s" else ""} (-$lodgingCost Ryō for meals & lodging). Fatigue dropped to ${updatedProg.fatigue}% and vitals fully recovered.")
            } else {
                append("Low on Ryō — camped in basic barracks for $days day${if (days > 1) "s" else ""} (free). Partial recovery: Fatigue ${updatedProg.fatigue}%.")
            }
            if (clearedInjury) append(" Your injury has fully healed!")
            else if (remainingRecovery > 0) append(" $remainingRecovery recovery day(s) remaining.")
        }
        OperationResult.Success(msg)
    }

    suspend fun discoverPrimaryElement(slotId: String): OperationResult<ChakraElement> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (progression.affinityDiscovered && progression.primaryElement != null) {
            return@withContext OperationResult.Success(progression.primaryElement)
        }
        if (character.level < 2 && progression.chakraControl < 12) {
            return@withContext OperationResult.Failure(
                "Your chakra flow is not yet steady enough for Chakra Induction Paper. Reach Level 2 or Chakra Control 12 first."
            )
        }
        val seedHash = world.worldSeed xor character.characterId.hashCode().toLong()
        val element = ProgressionEngine.determinePrimaryElement(character.clanId, seedHash)
        val reaction = when (element) {
            ChakraElement.FIRE -> "The chakra paper ignited into clean ash."
            ChakraElement.WIND -> "The chakra paper sliced neatly in two."
            ChakraElement.LIGHTNING -> "The chakra paper crinkled sharply with static."
            ChakraElement.EARTH -> "The chakra paper turned brittle and crumbled to dust."
            ChakraElement.WATER -> "The chakra paper grew damp with cool moisture."
        }
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()

        database.withTransaction {
            progressionDao.upsert(
                progression.copy(
                    primaryElement = element,
                    affinityDiscovered = true
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.DISCOVERY,
                    title = "Chakra Affinity Discovered: ${element.displayName}",
                    body = "$reaction Your primary elemental nature is ${element.displayName} (strong vs. ${element.strongAgainst().displayName}, weak vs. ${element.weakAgainst().displayName}).",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(element)
    }

    suspend fun requestMentorship(
        slotId: String,
        mentorId: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val mentor = findMentorById(mentorId)
            ?: return@withContext OperationResult.Failure("Mentor not found.")

        if (mentor.villageId != character.villageId) {
            return@withContext OperationResult.Failure("${mentor.name} teaches in another village.")
        }
        if (mentor.clanId != null && mentor.clanId != character.clanId) {
            return@withContext OperationResult.Failure("${mentor.name} only instructs members of their own clan.")
        }
        if (character.level < mentor.minLevel) {
            return@withContext OperationResult.Failure("${mentor.name} requires Level ${mentor.minLevel}+ (currently ${character.level}).")
        }
        if (progression.chakraControl < mentor.minChakraControl) {
            return@withContext OperationResult.Failure("${mentor.name} requires Chakra Control ${mentor.minChakraControl}+ (currently ${progression.chakraControl}).")
        }
        if (character.villageReputation < mentor.minReputation) {
            return@withContext OperationResult.Failure("${mentor.name} requires Village Reputation ${mentor.minReputation}+ (currently ${character.villageReputation}).")
        }

        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()
        database.withTransaction {
            progressionDao.upsert(
                progression.copy(
                    activeMentorId = mentor.id,
                    mentorRelationship = progression.mentorRelationship.coerceAtLeast(15)
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.RELATIONSHIP,
                    title = "Mentorship Begun: ${mentor.name}",
                    body = "${mentor.name} (${mentor.rank.displayName}, ${mentor.specialization}) agreed to instruct you. ${mentor.availability}.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("${mentor.name} is now your active mentor (+${mentor.trainingBonusPercent}% ${mentor.trainingFocus.displayName} & Specialized Training unlocked).")
    }

    suspend fun attemptAcademyGraduation(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (character.rank != NinjaRank.ACADEMY_STUDENT) {
            return@withContext OperationResult.Failure("You have already graduated from the Academy.")
        }
        val roadmap = ProgressionEngine.evaluateRankRoadmap(character, progression)
        val geninGate = roadmap.firstOrNull { it.targetRank == NinjaRank.GENIN }
        if (geninGate == null || !geninGate.isEligibleNow) {
            return@withContext OperationResult.Failure(
                "Not yet eligible for Academy Graduation: ${geninGate?.unmetReasons?.joinToString("; ")}"
            )
        }

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 1)
        val promotedChar = character.copy(
            rank = NinjaRank.GENIN,
            ageYears = character.ageYears + yearsPassed,
            ryo = character.ryo + 150L,
            villageReputation = character.villageReputation + 5,
            currentActivity = "Graduated as a Genin of ${character.villageName}"
        )
        val updatedProg = progression.copy(
            academyGraduated = true,
            unspentAttributePoints = progression.unspentAttributePoints + 2,
            trainingAllowance = (progression.trainingAllowance + ProgressionEngine.FIELD_DRILLS_EARNED).coerceAtMost(ProgressionEngine.MAX_TRAINING_ALLOWANCE)
        )
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(promotedChar)
            progressionDao.upsert(updatedProg)
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.CHRONICLE,
                    title = "Promoted to Genin!",
                    body = "You passed the Academy Graduation Exam and received your ${character.villageName} forehead protector (+150 Ryō, +5 Village Reputation, +2 Attribute Points).",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Congratulations! You passed the Academy Graduation Exam and earned the rank of Genin (+150 Ryō, +2 Attribute Points).")
    }

    suspend fun learnJutsu(
        slotId: String,
        jutsuId: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val jutsu = findJutsuById(jutsuId)
            ?: return@withContext OperationResult.Failure("Jutsu not found.")

        if (knownJutsuDao.isKnown(character.characterId, jutsuId)) {
            return@withContext OperationResult.Failure("You already know ${jutsu.name}.")
        }
        val unmet = CombatEngine.checkJutsuLearnEligibility(jutsu, character, progression)
        if (unmet.isNotEmpty()) {
            return@withContext OperationResult.Failure("Cannot learn ${jutsu.name}: ${unmet.joinToString("; ")}")
        }

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, jutsu.trainingDaysToLearn)
        val updatedChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            ryo = (character.ryo - jutsu.ryoCostToLearn).coerceAtLeast(0L),
            currentActivity = "Learned ${jutsu.name}"
        )
        val updatedProg = progression.copy(
            fatigue = (progression.fatigue + 15).coerceAtMost(100)
        )
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(updatedChar)
            progressionDao.upsert(updatedProg)
            knownJutsuDao.insert(KnownJutsuEntity(characterId = character.characterId, jutsuId = jutsu.id, learnedAtEpochMs = now))
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.DISCOVERY,
                    title = "Learned ${jutsu.name} (${jutsu.rank.displayName})",
                    body = "Spent ${jutsu.trainingDaysToLearn} day(s) studying via ${jutsu.learningMethod} to master ${jutsu.name}.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Learned ${jutsu.name} (${jutsu.trainingDaysToLearn} day(s), -${jutsu.ryoCostToLearn} Ryō)!")
    }

    suspend fun startCombatSession(
        slotId: String,
        encounter: CombatEncounterPreset
    ): OperationResult<CombatBattleState> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (!character.isAlive) {
            return@withContext OperationResult.Failure("Deceased characters cannot enter combat.")
        }
        if (progression.injurySeverity == InjurySeverity.SERIOUS) {
            return@withContext OperationResult.Failure("You have a Serious Injury (${progression.recoveryDaysRemaining} day(s) left). Recover before fighting.")
        }
        val ownedInventory = inventoryDao.getForCharacter(character.characterId)
        val equippedItems = ownedInventory
            .filter { it.isEquipped }
            .mapNotNull { findItemById(it.itemId) }
        val bonuses = EconomyEngine.computeEquipmentBonuses(equippedItems)
        val bandages = ownedInventory.firstOrNull { it.itemId == "med_bandage_roll" }?.quantity ?: 0
        val pills = ownedInventory.firstOrNull { it.itemId == "cons_soldier_pill" }?.quantity ?: 0
        OperationResult.Success(
            CombatEngine.startBattle(
                character = character,
                progression = progression,
                encounter = encounter,
                equipmentAttackBonus = bonuses.attackBonus,
                equipmentDefenseBonus = bonuses.defenseBonus,
                equipmentSpeedBonus = bonuses.speedBonus,
                initialBandages = bandages,
                initialSoldierPills = pills
            )
        )
    }

    suspend fun commitBattleOutcome(
        slotId: String,
        battle: CombatBattleState
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 1)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()
        val fullName = "${character.firstName} ${character.surname}".trim()
        val remainingBandages = battle.playerItems[CombatFieldItem.BANDAGE] ?: 0
        val remainingPills = battle.playerItems[CombatFieldItem.SOLDIER_PILL] ?: 0

        suspend fun syncCombatConsumables() {
            if (remainingBandages <= 0) inventoryDao.deleteItem(character.characterId, "med_bandage_roll")
            else inventoryDao.upsert(InventoryItemEntity(character.characterId, "med_bandage_roll", remainingBandages, false))
            if (remainingPills <= 0) inventoryDao.deleteItem(character.characterId, "cons_soldier_pill")
            else inventoryDao.upsert(InventoryItemEntity(character.characterId, "cons_soldier_pill", remainingPills, false))
        }

        return@withContext when (battle.status) {
            CombatOutcomeStatus.VICTORY -> {
                val baseChar = character.copy(
                    ageYears = character.ageYears + yearsPassed,
                    currentHealth = battle.player.currentHealth.coerceAtLeast(1),
                    currentChakra = battle.player.currentChakra,
                    currentStamina = battle.player.currentStamina,
                    ryo = character.ryo + battle.encounter.ryoReward,
                    currentActivity = "Victorious against ${battle.encounter.enemyName}"
                )
                val baseProg = progression.copy(
                    fatigue = (progression.fatigue + 18).coerceAtMost(100),
                    trainingAllowance = (progression.trainingAllowance + ProgressionEngine.FIELD_DRILLS_EARNED).coerceAtMost(ProgressionEngine.MAX_TRAINING_ALLOWANCE)
                )
                val (leveledChar, leveledProg, levelsGained) = ProgressionEngine.applyExperience(
                    baseChar, baseProg, battle.encounter.xpReward
                )
                database.withTransaction {
                    worldStateDao.upsert(updatedWorld)
                    characterDao.upsert(leveledChar)
                    progressionDao.upsert(leveledProg)
                    journalDao.insert(
                        JournalEntryEntity(
                            entryId = "journal-${UUID.randomUUID()}",
                            worldStateId = world.worldStateId,
                            characterId = character.characterId,
                            category = JournalCategory.CHRONICLE,
                            title = "Victory: ${battle.encounter.title}",
                            body = "Defeated ${battle.encounter.enemyName} (${battle.encounter.enemyRank.displayName}) at ${battle.encounter.terrain.displayName}. Earned ${battle.encounter.xpReward} XP and ${battle.encounter.ryoReward} Ryō.",
                            inGameDate = dateText,
                            createdAtEpochMs = now
                        )
                    )
                    saveSlotDao.touchLastSaved(slotId, now)
                    syncCombatConsumables()
                }
                val lvlNote = if (levelsGained > 0) " Reached Level ${leveledChar.level}!" else ""
                OperationResult.Success("Victory recorded (+${battle.encounter.xpReward} XP, +${battle.encounter.ryoReward} Ryō).$lvlNote")
            }
            CombatOutcomeStatus.ESCAPED -> {
                val updatedChar = character.copy(
                    ageYears = character.ageYears + yearsPassed,
                    currentHealth = battle.player.currentHealth.coerceAtLeast(1),
                    currentChakra = battle.player.currentChakra,
                    currentStamina = battle.player.currentStamina,
                    currentActivity = "Retreated from ${battle.encounter.enemyName}"
                )
                val updatedProg = progression.copy(fatigue = (progression.fatigue + 14).coerceAtMost(100))
                database.withTransaction {
                    worldStateDao.upsert(updatedWorld)
                    characterDao.upsert(updatedChar)
                    progressionDao.upsert(updatedProg)
                    journalDao.insert(
                        JournalEntryEntity(
                            entryId = "journal-${UUID.randomUUID()}",
                            worldStateId = world.worldStateId,
                            characterId = character.characterId,
                            category = JournalCategory.CHRONICLE,
                            title = "Tactical Retreat",
                            body = "Disengaged from ${battle.encounter.enemyName} at ${battle.encounter.terrain.displayName} and lived to fight another day.",
                            inGameDate = dateText,
                            createdAtEpochMs = now
                        )
                    )
                    saveSlotDao.touchLastSaved(slotId, now)
                    syncCombatConsumables()
                }
                OperationResult.Success("You escaped safely and returned to ${character.villageName}.")
            }
            CombatOutcomeStatus.DEFEATED_SPARRING -> {
                val updatedChar = character.copy(
                    ageYears = character.ageYears + yearsPassed,
                    currentHealth = (character.maxHealth * 0.25).toInt().coerceAtLeast(15),
                    currentChakra = battle.player.currentChakra,
                    currentStamina = 10,
                    currentActivity = "Recovering from sparring defeat"
                )
                val updatedProg = progression.copy(
                    fatigue = (progression.fatigue + 25).coerceAtMost(100),
                    injurySeverity = InjurySeverity.MINOR,
                    recoveryDaysRemaining = 2
                )
                database.withTransaction {
                    worldStateDao.upsert(updatedWorld)
                    characterDao.upsert(updatedChar)
                    progressionDao.upsert(updatedProg)
                    journalDao.insert(
                        JournalEntryEntity(
                            entryId = "journal-${UUID.randomUUID()}",
                            worldStateId = world.worldStateId,
                            characterId = character.characterId,
                            category = JournalCategory.CHRONICLE,
                            title = "Sparring Defeat",
                            body = "Besting by ${battle.encounter.enemyName} in sparring left a Minor Injury (2 days recovery).",
                            inGameDate = dateText,
                            createdAtEpochMs = now
                        )
                    )
                    saveSlotDao.touchLastSaved(slotId, now)
                    syncCombatConsumables()
                }
                OperationResult.Success("Sparring match ended in defeat. You sustained a Minor Injury (2 recovery days).")
            }
            CombatOutcomeStatus.DEFEATED_KILLED -> {
                val cause = "Killed in combat by ${battle.encounter.enemyName} (${battle.encounter.enemyRank.displayName}) at ${battle.encounter.terrain.displayName}"
                database.withTransaction {
                    worldStateDao.upsert(updatedWorld)
                    characterDao.markDeceased(character.characterId, cause)
                    saveSlotDao.updateStatus(
                        slotId = slotId,
                        status = SaveSlotStatus.DECEASED,
                        deathSealed = true,
                        timestampMs = now
                    )
                    if (!deathRecordDao.isCharacterPermanentlyDead(character.characterId)) {
                        deathRecordDao.insert(
                            DeathRecordEntity(
                                recordId = "death-${UUID.randomUUID()}",
                                worldStateId = world.worldStateId,
                                characterId = character.characterId,
                                fullName = fullName,
                                ageAtDeath = character.ageYears,
                                clanName = character.clanName,
                                villageName = character.villageName,
                                rankAtDeath = character.rank,
                                causeOfDeath = cause,
                                accomplishmentsSummary = "Reached Level ${character.level} (${character.rank.displayName}) after ${progression.totalTrainingSessions} training sessions.",
                                legacyNote = "Forever remembered in the Hall of Legacy.",
                                inGameDateOfDeath = dateText,
                                recordedAtEpochMs = now
                            )
                        )
                    }
                    journalDao.insert(
                        JournalEntryEntity(
                            entryId = "journal-${UUID.randomUUID()}",
                            worldStateId = world.worldStateId,
                            characterId = character.characterId,
                            category = JournalCategory.LEGACY,
                            title = "Fallen in Battle",
                            body = "$fullName fell permanently: $cause.",
                            inGameDate = dateText,
                            createdAtEpochMs = now
                        )
                    )
                }
                OperationResult.Success("$fullName has died permanently. Their name is etched into the Hall of Legacy.")
            }
            CombatOutcomeStatus.ONGOING -> OperationResult.Failure("Battle is still ongoing.")
        }
    }

    suspend fun travelToLocation(
        slotId: String,
        preview: TravelPreview
    ): OperationResult<TravelOrExploreOutcome> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (!character.isAlive) {
            return@withContext OperationResult.Failure("Deceased characters cannot travel.")
        }
        if (character.currentLocationId == preview.destination.id) {
            return@withContext OperationResult.Failure("You are already at ${preview.destination.name}.")
        }
        if (character.isRogue && preview.destination.id == character.villageId) {
            return@withContext OperationResult.Failure(
                "You are a wanted Rogue Ninja! ${preview.destination.name}'s barrier guards will arrest you on sight."
            )
        }

        val outcome = TravelEngine.resolveTravelEvent(
            preview = preview,
            isRogue = character.isRogue,
            wantedLevel = character.wantedLevel,
            playerSpeed = progression.speed
        )
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, outcome.daysElapsed)
        val baseChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            currentLocationId = preview.destination.id,
            currentLocation = preview.destination.name,
            currentHealth = (character.currentHealth + outcome.healthDelta).coerceIn(10, character.maxHealth),
            currentStamina = (character.currentStamina - preview.staminaCost).coerceAtLeast(10),
            ryo = (character.ryo + outcome.ryoDelta).coerceAtLeast(0L),
            currentActivity = "Traveled to ${preview.destination.name}"
        )
        val baseProg = progression.copy(
            fatigue = (progression.fatigue + preview.estimatedDays * 10).coerceAtMost(100)
        )
        val (leveledChar, leveledProg, _) = ProgressionEngine.applyExperience(baseChar, baseProg, outcome.xpGained)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        // Reveal non-secret neighbors of destination progressively
        val newDiscoveries = buildList {
            add(DiscoveredLocationEntity(world.worldStateId, preview.destination.id, now))
            preview.destination.connectedIds.forEach { nId ->
                val neighbor = contentLoader.findLocationById(nId)
                if (neighbor != null && !neighbor.isSecret) {
                    add(DiscoveredLocationEntity(world.worldStateId, nId, now))
                }
            }
        }

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(leveledChar)
            progressionDao.upsert(leveledProg)
            discoveredLocationDao.insertAll(newDiscoveries)
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.DISCOVERY,
                    title = "Arrived at ${preview.destination.name}",
                    body = outcome.narrative,
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(outcome)
    }

    suspend fun exploreCurrentLocation(slotId: String): OperationResult<TravelOrExploreOutcome> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val currentLoc = contentLoader.findLocationById(character.currentLocationId)
            ?: return@withContext OperationResult.Failure("Current location unknown.")

        val discovered = discoveredLocationDao.getIdsForWorld(world.worldStateId).toSet()
        val undiscoveredNeighbors = currentLoc.connectedIds
            .filter { it !in discovered }
            .mapNotNull { contentLoader.findLocationById(it) }

        val weather = TravelEngine.rollWeather(world.season, currentLoc.nation)
        val (outcome, newlyFound) = TravelEngine.resolveExploration(
            currentLocation = currentLoc,
            undiscoveredNeighbors = undiscoveredNeighbors,
            weather = weather,
            perception = progression.perception,
            isRogue = character.isRogue
        )
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, outcome.daysElapsed)
        val baseChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            currentHealth = (character.currentHealth + outcome.healthDelta).coerceIn(10, character.maxHealth),
            currentStamina = (character.currentStamina - 16).coerceAtLeast(10),
            ryo = (character.ryo + outcome.ryoDelta).coerceAtLeast(0L),
            currentActivity = "Explored ${currentLoc.name}"
        )
        val baseProg = progression.copy(fatigue = (progression.fatigue + 14).coerceAtMost(100))
        val (leveledChar, leveledProg, _) = ProgressionEngine.applyExperience(baseChar, baseProg, outcome.xpGained)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(leveledChar)
            progressionDao.upsert(leveledProg)
            newlyFound?.let {
                discoveredLocationDao.insert(DiscoveredLocationEntity(world.worldStateId, it.id, now))
            }
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.DISCOVERY,
                    title = if (newlyFound != null) "Discovered ${newlyFound.name}!" else "Explored ${currentLoc.name}",
                    body = outcome.narrative,
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(outcome)
    }

    suspend fun visitMedicalClinic(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val fee = 60L
        if (character.ryo < fee) {
            return@withContext OperationResult.Failure("Medical treatment costs $fee Ryō (you have ${character.ryo} Ryō).")
        }
        val now = System.currentTimeMillis()
        database.withTransaction {
            characterDao.upsert(
                character.copy(
                    ryo = character.ryo - fee,
                    currentHealth = character.maxHealth,
                    currentChakra = character.maxChakra,
                    currentStamina = character.maxStamina,
                    currentActivity = "Treated at village medical clinic"
                )
            )
            progressionDao.upsert(
                progression.copy(
                    fatigue = 0,
                    injurySeverity = InjurySeverity.NONE,
                    recoveryDaysRemaining = 0
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Medical ninja treated your wounds (-$fee Ryō). Health, Chakra, Stamina, and Injuries fully restored.")
    }

    suspend fun defectBecomeRogue(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")

        if (character.isRogue) {
            return@withContext OperationResult.Failure("You are already a Rogue Ninja.")
        }
        val initialBounty = (500L + character.level * 150L)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()

        database.withTransaction {
            characterDao.upsert(
                character.copy(
                    isRogue = true,
                    bountyRyo = initialBounty,
                    wantedLevel = 1,
                    villageReputation = -100,
                    currentLocationId = "rogue_whisper_cavern",
                    currentLocation = "Whispering Cavern Hideout",
                    currentActivity = "Defected as a Wanted Rogue Ninja"
                )
            )
            // Reveal rogue hideout immediately upon defection
            discoveredLocationDao.insert(DiscoveredLocationEntity(world.worldStateId, "rogue_whisper_cavern", now))
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.WORLD_EVENT,
                    title = "Defected: Marked in the Bingo Book",
                    body = "You slashed your ${character.villageName} forehead protector and fled into the night. A bounty of $initialBounty Ryō has been placed on your head, and Hunter-nin now patrol for your trail.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("You are now a Rogue Ninja (Bounty: $initialBounty Ryō). You slipped away to Whispering Cavern Hideout.")
    }

    suspend fun executeMissionChoice(
        slotId: String,
        mission: MissionDefinition,
        choice: MissionDecisionChoice,
        preludeChoice: MissionPreludeChoice? = null
    ): OperationResult<MissionResolutionResult> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (!character.isAlive) {
            return@withContext OperationResult.Failure("Deceased characters cannot accept missions.")
        }
        val allRecords = missionRecordDao.getForCharacter(character.characterId)
        val resolvedOutcomes = allRecords
            .filter { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.FAILED }
            .associate { it.missionId to it.status }
        val eligibilityError = MissionEngine.checkEligibility(mission, character, resolvedOutcomes)
        if (eligibilityError != null) {
            return@withContext OperationResult.Failure(eligibilityError)
        }

        val (branchDiffMod, _) = MissionEngine.storyBranchModifier(mission, resolvedOutcomes)
        val result = MissionEngine.resolveChoice(
            mission = mission,
            choice = choice,
            character = character,
            progression = progression,
            difficultyModifier = branchDiffMod,
            preludeChoice = preludeChoice
        )
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, result.daysElapsed)
        val baseChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            ryo = (character.ryo + result.ryoDelta).coerceAtLeast(0L),
            villageReputation = character.villageReputation + result.reputationDelta,
            bountyRyo = character.bountyRyo + result.bountyDelta,
            wantedLevel = if (character.isRogue && result.bountyDelta > 0) (character.wantedLevel + 1).coerceAtMost(5) else character.wantedLevel,
            currentHealth = (character.currentHealth + result.healthDelta).coerceIn(10, character.maxHealth),
            currentStamina = (character.currentStamina - 20).coerceAtLeast(10),
            currentActivity = "${result.status.displayName}: ${mission.title}"
        )
        val baseProg = progression.copy(
            fatigue = (progression.fatigue + 16).coerceAtMost(100),
            completedMissionsCount = progression.completedMissionsCount + if (result.status == MissionStatus.COMPLETED) 1 else 0,
            trainingAllowance = (progression.trainingAllowance + ProgressionEngine.FIELD_DRILLS_EARNED).coerceAtMost(ProgressionEngine.MAX_TRAINING_ALLOWANCE)
        )
        val (leveledChar, leveledProg, _) = ProgressionEngine.applyExperience(baseChar, baseProg, result.xpGained)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        // Apply real geopolitical world consequences for Story Arc outcomes (both Success and Failure!)
        ensureWorldSimulationSeeded(world.worldStateId)
        val villages = worldSimDao.getVillages(world.worldStateId)
        val homeVillageState = villages.firstOrNull { it.villageId == character.villageId } ?: villages.firstOrNull()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(leveledChar)
            progressionDao.upsert(leveledProg)
            missionRecordDao.insert(
                MissionRecordEntity(
                    recordId = "mrec-${UUID.randomUUID()}",
                    characterId = character.characterId,
                    missionId = mission.id,
                    missionTitle = mission.title,
                    rank = mission.rank,
                    status = result.status,
                    decisionTaken = result.chosenLabel,
                    outcomeSummary = result.narrative,
                    inGameDate = dateText,
                    recordedAtEpochMs = now
                )
            )
            if (mission.storyArcId != null && homeVillageState != null) {
                val tensionShift = when {
                    result.status == MissionStatus.FAILED && mission.storyChapter == 1 -> 12
                    result.status == MissionStatus.FAILED && mission.storyChapter == 2 -> 15
                    result.status == MissionStatus.FAILED && mission.storyChapter == 3 -> 20
                    result.status == MissionStatus.COMPLETED && mission.storyChapter == 3 -> -15
                    else -> -5
                }
                val securityShift = if (result.status == MissionStatus.FAILED) -10 else 5
                val newTension = (homeVillageState.politicalTension + tensionShift).coerceIn(0, 100)
                worldSimDao.upsertVillage(
                    homeVillageState.copy(
                        politicalTension = newTension,
                        securityLevel = (homeVillageState.securityLevel + securityShift).coerceIn(10, 100),
                        allianceStatus = WorldSimulationEngine.allianceStatusForTension(newTension)
                    )
                )
                worldSimDao.insertEvent(
                    WorldEventRecordEntity(
                        recordId = "wevt-${UUID.randomUUID()}",
                        worldStateId = world.worldStateId,
                        templateId = "story_${mission.id}_${result.status.name.lowercase()}",
                        title = "${mission.title} — ${if (result.status == MissionStatus.COMPLETED) "Contained" else "Fallout"}",
                        category = if (result.status == MissionStatus.FAILED) WorldEventCategory.BORDER_CONFLICT else WorldEventCategory.POLITICAL_TENSION,
                        affectedVillageName = homeVillageState.villageName,
                        description = result.narrative,
                        inGameDate = dateText,
                        recordedAtEpochMs = now
                    )
                )
            }
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.MISSION,
                    title = "${result.status.displayName}: ${mission.title} (${mission.rank.displayName})",
                    body = "${result.narrative} [Choice: ${result.chosenLabel} | XP +${result.xpGained}, Ryō +${result.ryoDelta}, Rep ${if (result.reputationDelta >= 0) "+${result.reputationDelta}" else "${result.reputationDelta}"}]",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(result)
    }

    suspend fun abandonMission(
        slotId: String,
        mission: MissionDefinition
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()

        database.withTransaction {
            characterDao.upsert(
                character.copy(
                    villageReputation = character.villageReputation - 5,
                    currentActivity = "Abandoned ${mission.title}"
                )
            )
            missionRecordDao.insert(
                MissionRecordEntity(
                    recordId = "mrec-${UUID.randomUUID()}",
                    characterId = character.characterId,
                    missionId = mission.id,
                    missionTitle = mission.title,
                    rank = mission.rank,
                    status = MissionStatus.ABANDONED,
                    decisionTaken = "Abandoned mission",
                    outcomeSummary = "You withdrew from the assignment before completion (-5 Reputation).",
                    inGameDate = dateText,
                    recordedAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.MISSION,
                    title = "Abandoned: ${mission.title}",
                    body = "You abandoned the ${mission.rank.displayName} contract, losing 5 Village Reputation.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Mission '${mission.title}' abandoned (-5 Reputation).")
    }

    suspend fun ensureWorldNpcsSeeded(worldStateId: String) = withContext(Dispatchers.IO) {
        val existing = npcDao.getStatesForWorld(worldStateId)
        if (existing.isEmpty()) {
            val seeded = contentLoader.loadNpcs().map { def ->
                NpcStateEntity(
                    worldStateId = worldStateId,
                    npcId = def.id,
                    ageYears = def.startingAge,
                    rank = def.startingRank
                )
            }
            npcDao.insertStates(seeded)
        }
    }

    suspend fun interactWithNpc(
        slotId: String,
        npcId: String,
        interaction: NpcInteractionType
    ): OperationResult<NpcInteractionOutcome> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val def = findNpcById(npcId)
            ?: return@withContext OperationResult.Failure("NPC not found.")

        ensureWorldNpcsSeeded(world.worldStateId)
        val currentState = npcDao.getState(world.worldStateId, npcId)
            ?: NpcStateEntity(world.worldStateId, def.id, def.startingAge, def.startingRank)

        val currentAbsDay = NpcEngine.absoluteDay(world.currentYear, world.currentMonth, world.currentDay)
        val validation = NpcEngine.validateInteraction(
            playerAge = character.ageYears,
            playerRyo = character.ryo,
            playerStamina = character.currentStamina,
            playerFatigue = progression.fatigue,
            def = def,
            state = currentState,
            interaction = interaction,
            currentAbsDay = currentAbsDay
        )
        if (validation.errorMessage != null) {
            return@withContext OperationResult.Failure(validation.errorMessage)
        }

        val (updatedNpc, memorySummary, outcome) = NpcEngine.applyInteraction(
            def = def,
            state = currentState,
            interaction = interaction,
            currentAbsDay = currentAbsDay,
            playerIntelligence = progression.intelligence,
            playerTaijutsu = progression.taijutsu,
            playerReputation = character.villageReputation
        )
        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 1)
        val agedChar = character.copy(
            ageYears = character.ageYears + yearsPassed,
            ryo = (character.ryo - validation.ryoCost).coerceAtLeast(0L),
            currentStamina = (character.currentStamina - validation.staminaCost).coerceAtLeast(0)
        )
        val updatedProg = progression.copy(
            fatigue = (progression.fatigue + validation.fatigueCost).coerceAtMost(100)
        )
        val (leveledChar, leveledProg, _) = ProgressionEngine.applyExperience(agedChar, updatedProg, outcome.xpGained)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(leveledChar)
            progressionDao.upsert(leveledProg)
            npcDao.upsertState(updatedNpc)
            npcDao.insertMemory(
                NpcMemoryEntity(
                    memoryId = "mem-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    npcId = npcId,
                    memoryType = interaction.memoryType,
                    summary = memorySummary,
                    inGameDate = dateText,
                    recordedAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.RELATIONSHIP,
                    title = "${interaction.label}: ${def.name}",
                    body = outcome.summary,
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(outcome)
    }

    suspend fun toggleTeamMember(
        slotId: String,
        npcId: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val def = findNpcById(npcId)
            ?: return@withContext OperationResult.Failure("NPC not found.")

        ensureWorldNpcsSeeded(world.worldStateId)
        val allStates = npcDao.getStatesForWorld(world.worldStateId)
        val target = allStates.firstOrNull { it.npcId == npcId }
            ?: return@withContext OperationResult.Failure("NPC state missing.")

        val currentlyInSquad = target.isTeammate || target.isTeamSensei
        if (!currentlyInSquad) {
            val eligibilityError = NpcEngine.checkTeamRecruitEligibility(character.ageYears, def, target)
            if (eligibilityError != null) {
                return@withContext OperationResult.Failure(eligibilityError)
            }
        }

        val now = System.currentTimeMillis()
        if (def.isJoninSensei && !def.isTeamEligible) {
            val newSenseiState = !target.isTeamSensei
            database.withTransaction {
                if (newSenseiState) {
                    allStates.filter { it.isTeamSensei && it.npcId != npcId }.forEach { old ->
                        npcDao.upsertState(old.copy(isTeamSensei = false))
                    }
                }
                npcDao.upsertState(target.copy(isTeamSensei = newSenseiState, teamSynergy = target.teamSynergy.coerceAtLeast(15)))
                saveSlotDao.touchLastSaved(slotId, now)
            }
            return@withContext OperationResult.Success(
                if (newSenseiState) "${def.name} is now your Jonin Squad Leader!" else "${def.name} stepped down as your squad leader."
            )
        }

        val currentlyTeammate = target.isTeammate
        if (!currentlyTeammate) {
            val activeTeammateCount = allStates.count { it.isTeammate }
            if (activeTeammateCount >= 2) {
                return@withContext OperationResult.Failure("A traditional shinobi team holds you plus up to 2 teammates. Dismiss one teammate first.")
            }
        }

        database.withTransaction {
            npcDao.upsertState(
                target.copy(
                    isTeammate = !currentlyTeammate,
                    teamSynergy = if (!currentlyTeammate) target.teamSynergy.coerceAtLeast(15) else target.teamSynergy
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(
            if (!currentlyTeammate) "${def.name} joined your three-person ninja squad!" else "${def.name} left your squad."
        )
    }

    suspend fun runTeamSynergyDrill(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val squad = npcDao.getStatesForWorld(world.worldStateId).filter { it.isTeammate || it.isTeamSensei }
        if (squad.isEmpty()) {
            return@withContext OperationResult.Failure("Recruit at least one teammate or Jonin Sensei before running a Team Drill.")
        }
        if (character.currentStamina < 25 || progression.fatigue >= 80) {
            return@withContext OperationResult.Failure("Too exhausted for a Team Synergy Drill (requires 25+ Stamina and <80% Fatigue).")
        }

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 2)
        val xpGain = (45L + squad.size * 15L)
        val (leveledChar, leveledProg, _) = ProgressionEngine.applyExperience(
            character.copy(
                ageYears = character.ageYears + yearsPassed,
                currentStamina = (character.currentStamina - 25).coerceAtLeast(0),
                currentActivity = "Completed Team Synergy Drill"
            ),
            progression.copy(fatigue = (progression.fatigue + 20).coerceAtMost(100)),
            xpGain
        )
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(leveledChar)
            progressionDao.upsert(leveledProg)
            squad.forEach { member ->
                val aged = NpcEngine.simulateNpcAging(member, yearsPassed)
                npcDao.upsertState(
                    aged.copy(
                        friendship = (aged.friendship + 3).coerceAtMost(100),
                        trust = (aged.trust + 4).coerceAtMost(100),
                        respect = (aged.respect + 3).coerceAtMost(100),
                        teamSynergy = (aged.teamSynergy + 8).coerceAtMost(100)
                    )
                )
                npcDao.insertMemory(
                    NpcMemoryEntity(
                        memoryId = "mem-${UUID.randomUUID()}",
                        worldStateId = world.worldStateId,
                        npcId = member.npcId,
                        memoryType = NpcMemoryType.SHARED_MISSION,
                        summary = "Drilled coordinated squad formations together.",
                        inGameDate = dateText,
                        recordedAtEpochMs = now
                    )
                )
            }
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Team Synergy Drill complete (2 days, -25 Stamina, +$xpGain XP, +8 Team Synergy across ${squad.size} squad member(s))!")
    }

    suspend fun ensureWorldSimulationSeeded(worldStateId: String) = withContext(Dispatchers.IO) {
        if (worldSimDao.getVillages(worldStateId).isEmpty()) {
            val world = worldStateDao.getById(worldStateId) ?: return@withContext
            worldSimDao.upsertVillages(WorldSimulationEngine.generateInitialVillageStates(worldStateId, world.worldSeed))
        }
    }

    suspend fun simulateWorldDispatchWeek(slotId: String, days: Int = 7): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")

        ensureWorldSimulationSeeded(world.worldStateId)
        val villages = worldSimDao.getVillages(world.worldStateId)
        val recentTemplateIds = worldSimDao.getRecentEventTemplateIds(world.worldStateId).toSet()

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, days)
        val absDay = updatedWorld.currentYear * 360 + updatedWorld.currentMonth * 30 + updatedWorld.currentDay
        val chosenEvent = WorldSimulationEngine.selectNextWorldEvent(
            templates = contentLoader.loadWorldEvents(),
            villages = villages,
            recentEventIds = recentTemplateIds,
            worldSeed = updatedWorld.worldSeed,
            absoluteDay = absDay
        ) ?: return@withContext OperationResult.Failure("No world events available.")

        val targetVillage = villages.firstOrNull { it.villageId == chosenEvent.affectedVillageId }
        val updatedVillage = targetVillage?.let { WorldSimulationEngine.applyEventToVillage(it, chosenEvent) }
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()

        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            if (yearsPassed > 0) {
                characterDao.upsert(character.copy(ageYears = character.ageYears + yearsPassed))
                npcDao.getStatesForWorld(world.worldStateId).forEach { npc ->
                    npcDao.upsertState(NpcEngine.simulateNpcAging(npc, yearsPassed))
                }
            }
            updatedVillage?.let { worldSimDao.upsertVillage(it) }
            worldSimDao.insertEvent(
                WorldEventRecordEntity(
                    recordId = "wevt-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    templateId = chosenEvent.id,
                    title = chosenEvent.title,
                    category = chosenEvent.category,
                    affectedVillageName = targetVillage?.villageName ?: "Five Great Nations",
                    description = chosenEvent.description,
                    inGameDate = dateText,
                    recordedAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.WORLD_EVENT,
                    title = "World Dispatch: ${chosenEvent.title}",
                    body = "${chosenEvent.description} (${targetVillage?.villageName ?: "Regional"})",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("World Dispatch (${chosenEvent.category.displayName}): ${chosenEvent.title}")
    }

    suspend fun toggleOrganizationMembership(
        slotId: String,
        orgId: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val org = getAllOrganizations().firstOrNull { it.id == orgId }
            ?: return@withContext OperationResult.Failure("Organization not found.")

        val isMember = worldSimDao.isMember(character.characterId, orgId)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()

        if (isMember) {
            database.withTransaction {
                worldSimDao.leaveOrganization(character.characterId, orgId)
                saveSlotDao.touchLastSaved(slotId, now)
            }
            return@withContext OperationResult.Success("You resigned from ${org.name}.")
        }

        val unmet = WorldSimulationEngine.checkOrganizationEligibility(org, character, progression)
        if (unmet.isNotEmpty()) {
            return@withContext OperationResult.Failure("Cannot join ${org.name}: ${unmet.joinToString("; ")}")
        }

        val updatedChar = if (org.id == "org_akatsuki") {
            character.copy(bountyRyo = character.bountyRyo + 1500L, wantedLevel = 5)
        } else if (org.id == "org_anbu") {
            character.copy(rank = NinjaRank.ANBU)
        } else {
            character
        }

        database.withTransaction {
            characterDao.upsert(updatedChar)
            worldSimDao.joinOrganization(
                CharacterOrganizationEntity(
                    characterId = character.characterId,
                    organizationId = org.id,
                    joinedAtInGameDate = dateText,
                    joinedAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.WORLD_EVENT,
                    title = "Joined ${org.name}",
                    body = "${org.description} (${org.perkSummary})",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Inducted into ${org.name}! ${org.perkSummary}")
    }

    suspend fun proposeMarriage(
        slotId: String,
        npcId: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val npcDef = findNpcById(npcId)
            ?: return@withContext OperationResult.Failure("NPC not found.")
        val npcState = npcDao.getState(world.worldStateId, npcId)
            ?: return@withContext OperationResult.Failure("NPC relationship not initialized.")

        val existingFamily = familyDao.getForCharacter(character.characterId)
        if (existingFamily.any { it.relation == FamilyRelation.SPOUSE }) {
            return@withContext OperationResult.Failure("You are already married.")
        }
        val eligible = (npcState.romance >= 45 || (npcState.trust >= 65 && npcState.friendship >= 60)) && npcState.hostility < 20
        if (!eligible) {
            return@withContext OperationResult.Failure(
                "${npcDef.name} is not ready for marriage yet (requires Romance 45+ or Trust 65+ & Friendship 60+)."
            )
        }
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()
        database.withTransaction {
            familyDao.insert(
                FamilyMemberEntity(
                    memberId = "fam-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    parentCharacterId = character.characterId,
                    name = npcDef.name,
                    relation = FamilyRelation.SPOUSE,
                    clanName = npcDef.clanName,
                    bloodlineId = null,
                    ageYears = npcState.ageYears,
                    birthInGameDate = dateText,
                    legacyNote = "Married to ${character.firstName} ${character.surname} in ${character.villageName}.",
                    createdAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.LEGACY,
                    title = "Married ${npcDef.name}",
                    body = "${character.firstName} ${character.surname} and ${npcDef.name} exchanged vows, uniting their households.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("You married ${npcDef.name}! You may now optionally raise children to carry your legacy.")
    }

    suspend fun raiseChild(
        slotId: String,
        childFirstName: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val cleanName = childFirstName.trim()
        if (cleanName.isBlank()) {
            return@withContext OperationResult.Failure("Please enter a name for your child.")
        }
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")

        val existingFamily = familyDao.getForCharacter(character.characterId)
        val spouse = existingFamily.firstOrNull { it.relation == FamilyRelation.SPOUSE }
            ?: return@withContext OperationResult.Failure("You must be married first to raise a biological child.")

        val fullName = "$cleanName ${character.surname}".trim()
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()
        database.withTransaction {
            familyDao.insert(
                FamilyMemberEntity(
                    memberId = "fam-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    parentCharacterId = character.characterId,
                    name = fullName,
                    relation = FamilyRelation.CHILD,
                    clanName = character.clanName,
                    bloodlineId = character.bloodlineId,
                    ageYears = 0,
                    birthInGameDate = dateText,
                    legacyNote = "Born to ${character.firstName} ${character.surname} and ${spouse.name}.",
                    createdAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.LEGACY,
                    title = "Birth of $fullName",
                    body = "$fullName was born into ${character.clanName} on $dateText. Should tragedy strike, they can carry forward your legacy in this same world.",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("$fullName has been welcomed into your family!")
    }

    suspend fun createSuccessorInSameWorld(
        predecessorCharacterId: String,
        mode: SuccessorMode,
        successorFirstName: String
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val cleanFirst = successorFirstName.trim()
        if (cleanFirst.isBlank()) {
            return@withContext OperationResult.Failure("Please enter a first name for the successor.")
        }
        val record = deathRecordDao.getByCharacterId(predecessorCharacterId)
            ?: return@withContext OperationResult.Failure("Death record not found.")

        val world = worldStateDao.getById(record.worldStateId)
            ?: return@withContext OperationResult.Failure("Original world state no longer exists—start a New World from the Main Menu.")
        val predecessorChar = characterDao.getById(record.characterId)

        val surname = if (mode == SuccessorMode.NEW_IN_SAME_WORLD) "" else predecessorChar?.surname.orEmpty()
        val fullName = "$cleanFirst $surname".trim()
        val inheritance = LegacyEngine.computeSuccessorInheritance(
            predecessor = record,
            predecessorRyo = predecessorChar?.ryo ?: 250L,
            predecessorReputation = predecessorChar?.villageReputation ?: 0,
            predecessorClanId = predecessorChar?.clanId ?: "clanless",
            predecessorBloodlineId = predecessorChar?.bloodlineId,
            mode = mode,
            successorName = fullName
        )

        val yearsJump = if (mode == SuccessorMode.BIOLOGICAL_CHILD) 12 else 2
        val (advancedWorld, _) = ProgressionEngine.advanceCalendar(world, yearsJump * 360)
        val nextWorld = advancedWorld.copy(generationNumber = world.generationNumber + 1)

        val newCharId = "char-${UUID.randomUUID()}"
        val newSlotId = "slot-${UUID.randomUUID()}"
        val villageId = predecessorChar?.villageId ?: "konohagakure"
        val villageName = record.villageName
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(nextWorld.currentYear, nextWorld.currentMonth, nextWorld.currentDay, nextWorld.season).formatted()

        val successorChar = CharacterEntity(
            characterId = newCharId,
            worldStateId = world.worldStateId,
            firstName = cleanFirst,
            surname = surname,
            gender = "Unspecified",
            appearanceDescription = "Carrying the quiet resolve of a new shinobi generation.",
            personality = "Determined",
            birthplace = villageName,
            clanId = inheritance.inheritedClanId,
            clanName = inheritance.inheritedClanName,
            backgroundId = if (mode == SuccessorMode.BIOLOGICAL_CHILD) "respected_ninja_child" else "ordinary_civilian",
            backgroundName = if (mode == SuccessorMode.BIOLOGICAL_CHILD) "Child of ${record.fullName}" else mode.displayName,
            familyHistory = inheritance.legacyChronicleNote,
            bloodlineId = inheritance.inheritedBloodlineId,
            bloodlineStatus = inheritance.inheritedBloodlineStatus,
            villageId = villageId,
            villageName = villageName,
            villageReputation = inheritance.inheritedReputation,
            currentLocationId = villageId,
            currentLocation = villageName,
            ageYears = 12,
            rank = NinjaRank.ACADEMY_STUDENT,
            level = 1,
            experience = 0L,
            currentHealth = 100,
            maxHealth = 100,
            currentChakra = 80,
            maxChakra = 80,
            currentStamina = 100,
            maxStamina = 100,
            ryo = inheritance.inheritedRyo,
            isAlive = true,
            currentActivity = "Continuing Generation ${nextWorld.generationNumber} in $villageName"
        )
        val successorSlot = SaveSlotEntity(
            slotId = newSlotId,
            slotName = "$fullName (Gen ${nextWorld.generationNumber} • $villageName)",
            worldStateId = world.worldStateId,
            characterId = newCharId,
            status = SaveSlotStatus.ACTIVE,
            createdAtEpochMs = now,
            lastSavedAtEpochMs = now,
            schemaVersion = ShinobiDatabase.SCHEMA_VERSION,
            deathSealed = false
        )

        database.withTransaction {
            worldStateDao.upsert(nextWorld)
            // Age surviving NPCs in this same persistent world
            npcDao.getStatesForWorld(world.worldStateId).forEach { npc ->
                npcDao.upsertState(NpcEngine.simulateNpcAging(npc, yearsJump))
            }
            characterDao.upsert(successorChar)
            progressionDao.upsert(buildInitialProgression(newCharId, inheritance.inheritedClanId))
            knownJutsuDao.insertAll(
                listOf(
                    KnownJutsuEntity(newCharId, "academy_clone", learnedAtEpochMs = now),
                    KnownJutsuEntity(newCharId, "academy_substitution", learnedAtEpochMs = now)
                )
            )
            saveSlotDao.upsert(successorSlot)
            familyDao.insert(
                FamilyMemberEntity(
                    memberId = "fam-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    parentCharacterId = newCharId,
                    name = record.fullName,
                    relation = FamilyRelation.ANCESTOR,
                    clanName = record.clanName,
                    bloodlineId = predecessorChar?.bloodlineId,
                    ageYears = record.ageAtDeath,
                    birthInGameDate = record.inGameDateOfDeath,
                    legacyNote = "Fallen predecessor (${record.rankAtDeath.displayName}): ${record.causeOfDeath}",
                    createdAtEpochMs = now
                )
            )
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = newCharId,
                    category = JournalCategory.LEGACY,
                    title = "Generation ${nextWorld.generationNumber} Begins: $fullName",
                    body = inheritance.legacyChronicleNote,
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
        }
        OperationResult.Success(newSlotId)
    }

    private fun starterInventory(characterId: String): List<InventoryItemEntity> = listOf(
        InventoryItemEntity(characterId, "wpn_iron_kunai", quantity = 1, isEquipped = true),
        InventoryItemEntity(characterId, "med_bandage_roll", quantity = 2, isEquipped = false),
        InventoryItemEntity(characterId, "cons_soldier_pill", quantity = 1, isEquipped = false),
        InventoryItemEntity(characterId, "mat_chakra_paper", quantity = 2, isEquipped = false)
    )

    suspend fun ensureStarterInventorySeeded(characterId: String) = withContext(Dispatchers.IO) {
        if (inventoryDao.getForCharacter(characterId).isEmpty()) {
            inventoryDao.insertAll(starterInventory(characterId))
        }
    }

    suspend fun buyItem(slotId: String, itemId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val item = findItemById(itemId)
            ?: return@withContext OperationResult.Failure("Item not found.")
        val shopType = item.shopType
            ?: return@withContext OperationResult.Failure("${item.name} is not sold in shops.")

        val shopErr = EconomyEngine.isShopAccessible(shopType, character.isRogue, character.currentLocationId, character.villageReputation)
        if (shopErr != null) return@withContext OperationResult.Failure(shopErr)
        if (character.ryo < item.buyPrice) {
            return@withContext OperationResult.Failure("Insufficient Ryō (need ${item.buyPrice}, have ${character.ryo}).")
        }

        val existing = inventoryDao.getItem(character.characterId, item.id)
        val now = System.currentTimeMillis()
        database.withTransaction {
            characterDao.upsert(character.copy(ryo = character.ryo - item.buyPrice))
            inventoryDao.upsert(
                InventoryItemEntity(
                    characterId = character.characterId,
                    itemId = item.id,
                    quantity = (existing?.quantity ?: 0) + 1,
                    isEquipped = existing?.isEquipped ?: false
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Purchased ${item.name} (-${item.buyPrice} Ryō).")
    }

    suspend fun sellItem(slotId: String, itemId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val item = findItemById(itemId)
            ?: return@withContext OperationResult.Failure("Item not found.")
        val owned = inventoryDao.getItem(character.characterId, item.id)
            ?: return@withContext OperationResult.Failure("You do not own ${item.name}.")
        if (item.buyPrice <= 0L) {
            return@withContext OperationResult.Failure("${item.name} cannot be sold.")
        }

        val payout = EconomyEngine.sellPriceOf(item)
        val newQty = owned.quantity - 1
        val now = System.currentTimeMillis()
        database.withTransaction {
            characterDao.upsert(character.copy(ryo = character.ryo + payout))
            if (newQty <= 0) {
                inventoryDao.deleteItem(character.characterId, item.id)
            } else {
                inventoryDao.upsert(owned.copy(quantity = newQty))
            }
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Sold ${item.name} for +$payout Ryō.")
    }

    suspend fun toggleEquipItem(slotId: String, itemId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val item = findItemById(itemId)
            ?: return@withContext OperationResult.Failure("Item not found.")
        val targetSlot = item.equipSlot
            ?: return@withContext OperationResult.Failure("${item.name} cannot be equipped.")
        val owned = inventoryDao.getItem(character.characterId, item.id)
            ?: return@withContext OperationResult.Failure("You do not own ${item.name}.")

        if (!owned.isEquipped) {
            if (character.level < item.minLevel) {
                return@withContext OperationResult.Failure("Requires Level ${item.minLevel}+ to equip ${item.name}.")
            }
            if (item.requiredClanId != null && character.clanId != item.requiredClanId) {
                return@withContext OperationResult.Failure("${item.name} is restricted to ${item.requiredClanId} clan members.")
            }
        }

        val allOwned = inventoryDao.getForCharacter(character.characterId)
        val now = System.currentTimeMillis()
        val equipping = !owned.isEquipped
        database.withTransaction {
            if (equipping) {
                // Unequip any other item in the same slot
                allOwned.filter { it.isEquipped && it.itemId != item.id }.forEach { other ->
                    val otherDef = findItemById(other.itemId)
                    if (otherDef?.equipSlot == targetSlot) {
                        inventoryDao.upsert(other.copy(isEquipped = false))
                    }
                }
            }
            inventoryDao.upsert(owned.copy(isEquipped = equipping))
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(if (equipping) "Equipped ${item.name} (${targetSlot.displayName})." else "Unequipped ${item.name}.")
    }

    suspend fun useConsumableItem(slotId: String, itemId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val item = findItemById(itemId)
            ?: return@withContext OperationResult.Failure("Item not found.")
        val owned = inventoryDao.getItem(character.characterId, item.id)
            ?: return@withContext OperationResult.Failure("You do not have ${item.name}.")

        if (item.hpRestore == 0 && item.chakraRestore == 0 && item.staminaRestore == 0 && !item.curesMinorInjury) {
            return@withContext OperationResult.Failure("${item.name} is not a consumable.")
        }

        val newQty = owned.quantity - 1
        val curedMinor = item.curesMinorInjury && progression.injurySeverity == InjurySeverity.MINOR
        val now = System.currentTimeMillis()
        database.withTransaction {
            characterDao.upsert(
                character.copy(
                    currentHealth = (character.currentHealth + item.hpRestore).coerceAtMost(character.maxHealth),
                    currentChakra = (character.currentChakra + item.chakraRestore).coerceAtMost(character.maxChakra),
                    currentStamina = (character.currentStamina + item.staminaRestore).coerceAtMost(character.maxStamina)
                )
            )
            if (curedMinor) {
                progressionDao.upsert(progression.copy(injurySeverity = InjurySeverity.NONE, recoveryDaysRemaining = 0))
            }
            if (newQty <= 0) inventoryDao.deleteItem(character.characterId, item.id)
            else inventoryDao.upsert(owned.copy(quantity = newQty))
            saveSlotDao.touchLastSaved(slotId, now)
        }
        val cureNote = if (curedMinor) " Minor Injury cured!" else ""
        OperationResult.Success("Used ${item.name}.$cureNote")
    }

    suspend fun craftRecipe(slotId: String, recipeId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)
        val recipe = getAllRecipes().firstOrNull { it.id == recipeId }
            ?: return@withContext OperationResult.Failure("Recipe not found.")
        val outputItem = findItemById(recipe.outputItemId)
            ?: return@withContext OperationResult.Failure("Output item missing.")

        val ownedList = inventoryDao.getForCharacter(character.characterId)
        val ownedMap = ownedList.associate { it.itemId to it.quantity }
        val unmet = EconomyEngine.checkCraftEligibility(recipe, ownedMap, progression)
        if (unmet.isNotEmpty()) {
            return@withContext OperationResult.Failure("Cannot craft ${outputItem.name}: ${unmet.joinToString("; ")}")
        }

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, recipe.daysRequired)
        val now = System.currentTimeMillis()
        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(
                character.copy(
                    ageYears = character.ageYears + yearsPassed,
                    currentActivity = "Crafted ${recipe.outputQuantity}x ${outputItem.name}"
                )
            )
            // Deduct ingredients
            recipe.ingredients.forEach { (ingId, costQty) ->
                val cur = ownedList.first { it.itemId == ingId }
                val left = cur.quantity - costQty
                if (left <= 0) inventoryDao.deleteItem(character.characterId, ingId)
                else inventoryDao.upsert(cur.copy(quantity = left))
            }
            // Add crafted output
            val existingOut = ownedList.firstOrNull { it.itemId == outputItem.id }
            inventoryDao.upsert(
                InventoryItemEntity(
                    characterId = character.characterId,
                    itemId = outputItem.id,
                    quantity = (existingOut?.quantity ?: 0) + recipe.outputQuantity,
                    isEquipped = existingOut?.isEquipped ?: false
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Crafted ${recipe.outputQuantity}x ${outputItem.name} (${recipe.daysRequired} day).")
    }

    suspend fun attemptRankPromotion(
        slotId: String,
        targetRank: NinjaRank
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        if (targetRank == NinjaRank.GENIN) return@withContext attemptAcademyGraduation(slotId)
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val gate = ProgressionEngine.evaluateRankRoadmap(character, progression)
            .firstOrNull { it.targetRank == targetRank }
            ?: return@withContext OperationResult.Failure("You already hold or exceed ${targetRank.displayName}.")

        if (!gate.isEligibleNow) {
            return@withContext OperationResult.Failure("Not yet eligible for ${targetRank.displayName}: ${gate.unmetReasons.joinToString("; ")}")
        }

        val (updatedWorld, yearsPassed) = ProgressionEngine.advanceCalendar(world, 2)
        val stipend = (targetRank.tier * 250L)
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(updatedWorld.currentYear, updatedWorld.currentMonth, updatedWorld.currentDay, updatedWorld.season).formatted()
        database.withTransaction {
            worldStateDao.upsert(updatedWorld)
            characterDao.upsert(
                character.copy(
                    rank = targetRank,
                    ageYears = character.ageYears + yearsPassed,
                    ryo = character.ryo + stipend,
                    villageReputation = character.villageReputation + 10,
                    currentActivity = "Promoted to ${targetRank.displayName} of ${character.villageName}"
                )
            )
            progressionDao.upsert(progression.copy(unspentAttributePoints = progression.unspentAttributePoints + 3))
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.CHRONICLE,
                    title = "Promoted to ${targetRank.displayName}!",
                    body = "Recognized by ${character.villageName} leadership and promoted to ${targetRank.displayName} (+$stipend Ryō, +10 Reputation, +3 Attribute Points).",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Promoted to ${targetRank.displayName}! (+$stipend Ryō, +3 Attribute Points)")
    }

    suspend fun unlockSecondaryElement(
        slotId: String,
        element: ChakraElement
    ): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        if (!progression.affinityDiscovered || progression.primaryElement == null) {
            return@withContext OperationResult.Failure("Discover your Primary Element first.")
        }
        if (progression.secondaryElement != null) {
            return@withContext OperationResult.Failure("Secondary Element (${progression.secondaryElement.displayName}) already mastered.")
        }
        if (element == progression.primaryElement) {
            return@withContext OperationResult.Failure("Choose an element different from your Primary Element (${progression.primaryElement.displayName}).")
        }
        if (character.level < 15 || progression.chakraControl < 35) {
            return@withContext OperationResult.Failure("Requires Level 15+ and Chakra Control 35+ to master a Secondary Element.")
        }
        val now = System.currentTimeMillis()
        database.withTransaction {
            progressionDao.upsert(progression.copy(secondaryElement = element))
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Mastered Secondary Elemental Nature: ${element.displayName}!")
    }

    suspend fun attemptBloodlineAwakening(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val progression = progressionDao.getByCharacterId(slot.characterId)
            ?: CharacterProgressionEntity(characterId = slot.characterId)

        val bloodlineDef = findBloodlineById(character.bloodlineId)
            ?: return@withContext OperationResult.Failure("You do not carry a dormant bloodline.")
        if (character.bloodlineStatus == BloodlineStatus.AWAKENED || character.bloodlineStatus == BloodlineStatus.MASTERED) {
            return@withContext OperationResult.Failure("${bloodlineDef.name} is already awakened.")
        }

        val (minLvl, minControl, minMissions) = when (bloodlineDef.id) {
            "byakugan" -> Triple(5, 16, 1)
            "sharingan" -> Triple(8, 18, 3)
            "hozuki", "hydrification" -> Triple(10, 20, 3)
            "wood_release_potential" -> Triple(35, 50, 15)
            else -> Triple(12, 22, 4)
        }
        val unmet = mutableListOf<String>()
        if (character.level < minLvl) unmet += "Level $minLvl+ (currently ${character.level})"
        if (progression.chakraControl < minControl) unmet += "Chakra Control $minControl+ (currently ${progression.chakraControl})"
        if (progression.completedMissionsCount < minMissions) unmet += "$minMissions+ completed missions (currently ${progression.completedMissionsCount})"
        if (unmet.isNotEmpty()) {
            return@withContext OperationResult.Failure("Awakening prerequisites not met: ${unmet.joinToString("; ")}")
        }

        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(world.currentYear, world.currentMonth, world.currentDay, world.season).formatted()
        database.withTransaction {
            characterDao.upsert(character.copy(bloodlineStatus = BloodlineStatus.AWAKENED))
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = world.worldStateId,
                    characterId = character.characterId,
                    category = JournalCategory.DISCOVERY,
                    title = "Bloodline Awakened: ${bloodlineDef.name}!",
                    body = "Through intense discipline and field trials, your dormant ${bloodlineDef.name} has finally awakened!",
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success("Your ${bloodlineDef.name} has AWAKENED! Bloodline techniques are now eligible in the Jutsu Library.")
    }

    suspend fun autoSaveSlot(slotId: String) = withContext(Dispatchers.IO) {
        saveSlotDao.touchLastSaved(slotId, System.currentTimeMillis())
    }

    suspend fun addJournalNote(
        slotId: String,
        title: String,
        body: String
    ): OperationResult<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return@withContext OperationResult.Failure("Both title and entry text are required.")
        }
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World state not found.")
        val now = System.currentTimeMillis()
        val dateText = WorldCalendar(
            world.currentYear,
            world.currentMonth,
            world.currentDay,
            world.season
        ).formatted()

        database.withTransaction {
            journalDao.insert(
                JournalEntryEntity(
                    entryId = "journal-${UUID.randomUUID()}",
                    worldStateId = slot.worldStateId,
                    characterId = slot.characterId,
                    category = JournalCategory.CHRONICLE,
                    title = cleanTitle,
                    body = cleanBody,
                    inGameDate = dateText,
                    createdAtEpochMs = now
                )
            )
            saveSlotDao.touchLastSaved(slotId, now)
        }
        OperationResult.Success(Unit)
    }

    suspend fun createManualBackup(slotId: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        val character = characterDao.getById(slot.characterId)
            ?: return@withContext OperationResult.Failure("Character record missing.")
        val world = worldStateDao.getById(slot.worldStateId)
            ?: return@withContext OperationResult.Failure("World record missing.")
        val journals = journalDao.getForCharacter(slot.characterId)
        val now = System.currentTimeMillis()

        val payload = SaveBackupPayload(
            exportedAtEpochMs = now,
            slotId = slot.slotId,
            slotName = slot.slotName,
            status = slot.status,
            deathSealed = slot.deathSealed,
            worldStateId = world.worldStateId,
            worldSeed = world.worldSeed,
            timelineName = world.timelineName,
            currentYear = world.currentYear,
            currentMonth = world.currentMonth,
            currentDay = world.currentDay,
            season = world.season,
            generationNumber = world.generationNumber,
            characterId = character.characterId,
            firstName = character.firstName,
            surname = character.surname,
            gender = character.gender,
            appearanceDescription = character.appearanceDescription,
            personality = character.personality,
            birthplace = character.birthplace,
            clanId = character.clanId,
            clanName = character.clanName,
            isCustomClan = character.isCustomClan,
            customClanTradition = character.customClanTradition,
            backgroundId = character.backgroundId,
            backgroundName = character.backgroundName,
            familyHistory = character.familyHistory,
            bloodlineId = character.bloodlineId,
            bloodlineStatus = character.bloodlineStatus,
            villageId = character.villageId,
            villageName = character.villageName,
            villageReputation = character.villageReputation,
            currentLocation = character.currentLocation,
            ageYears = character.ageYears,
            rank = character.rank,
            level = character.level,
            experience = character.experience,
            currentHealth = character.currentHealth,
            maxHealth = character.maxHealth,
            currentChakra = character.currentChakra,
            maxChakra = character.maxChakra,
            currentStamina = character.currentStamina,
            maxStamina = character.maxStamina,
            ryo = character.ryo,
            isAlive = character.isAlive,
            currentActivity = character.currentActivity,
            journalEntries = journals.map {
                JournalBackupItem(
                    entryId = it.entryId,
                    category = it.category,
                    title = it.title,
                    body = it.body,
                    inGameDate = it.inGameDate,
                    createdAtEpochMs = it.createdAtEpochMs
                )
            }
        )
        val file = backupManager.writeBackup(payload)
        saveSlotDao.touchLastSaved(slotId, now)
        OperationResult.Success(file.name)
    }

    suspend fun listBackups(): List<BackupFileSummary> = withContext(Dispatchers.IO) {
        backupManager.listBackups()
    }

    suspend fun restoreBackup(filePath: String): OperationResult<String> = withContext(Dispatchers.IO) {
        val result = backupManager.readAndVerifyBackup(File(filePath))
        val payload = when (result) {
            is BackupRestoreResult.Corrupted -> {
                return@withContext OperationResult.Failure("Backup verification failed: ${result.reason}")
            }
            is BackupRestoreResult.Valid -> result.payload
        }

        val isPermanentlyDead = deathRecordDao.isCharacterPermanentlyDead(payload.characterId)
        if (isPermanentlyDead && (payload.isAlive || payload.status == SaveSlotStatus.ACTIVE)) {
            return@withContext OperationResult.Failure(
                "Restore blocked: ${payload.firstName} ${payload.surname} has already died permanently in this world. Permanent death cannot be reversed by restoring an earlier backup."
            )
        }

        val now = System.currentTimeMillis()
        database.withTransaction {
            worldStateDao.upsert(
                WorldStateEntity(
                    worldStateId = payload.worldStateId,
                    worldSeed = payload.worldSeed,
                    timelineName = payload.timelineName,
                    currentYear = payload.currentYear,
                    currentMonth = payload.currentMonth,
                    currentDay = payload.currentDay,
                    season = payload.season,
                    generationNumber = payload.generationNumber,
                    createdAtEpochMs = now
                )
            )
            characterDao.upsert(
                CharacterEntity(
                    characterId = payload.characterId,
                    worldStateId = payload.worldStateId,
                    firstName = payload.firstName,
                    surname = payload.surname,
                    gender = payload.gender,
                    appearanceDescription = payload.appearanceDescription,
                    personality = payload.personality,
                    birthplace = payload.birthplace,
                    clanId = payload.clanId,
                    clanName = payload.clanName,
                    isCustomClan = payload.isCustomClan,
                    customClanTradition = payload.customClanTradition,
                    backgroundId = payload.backgroundId,
                    backgroundName = payload.backgroundName,
                    familyHistory = payload.familyHistory,
                    bloodlineId = payload.bloodlineId,
                    bloodlineStatus = payload.bloodlineStatus,
                    villageId = payload.villageId,
                    villageName = payload.villageName,
                    villageReputation = payload.villageReputation,
                    currentLocation = payload.currentLocation,
                    ageYears = payload.ageYears,
                    rank = payload.rank,
                    level = payload.level,
                    experience = payload.experience,
                    currentHealth = payload.currentHealth,
                    maxHealth = payload.maxHealth,
                    currentChakra = payload.currentChakra,
                    maxChakra = payload.maxChakra,
                    currentStamina = payload.currentStamina,
                    maxStamina = payload.maxStamina,
                    ryo = payload.ryo,
                    isAlive = payload.isAlive,
                    currentActivity = payload.currentActivity
                )
            )
            if (progressionDao.getByCharacterId(payload.characterId) == null) {
                progressionDao.upsert(buildInitialProgression(payload.characterId, payload.clanId))
            }
            saveSlotDao.upsert(
                SaveSlotEntity(
                    slotId = payload.slotId,
                    slotName = payload.slotName,
                    worldStateId = payload.worldStateId,
                    characterId = payload.characterId,
                    status = payload.status,
                    createdAtEpochMs = now,
                    lastSavedAtEpochMs = now,
                    schemaVersion = ShinobiDatabase.SCHEMA_VERSION,
                    deathSealed = payload.deathSealed
                )
            )
            journalDao.insertAll(
                payload.journalEntries.map { item ->
                    JournalEntryEntity(
                        entryId = item.entryId,
                        worldStateId = payload.worldStateId,
                        characterId = payload.characterId,
                        category = item.category,
                        title = item.title,
                        body = item.body,
                        inGameDate = item.inGameDate,
                        createdAtEpochMs = item.createdAtEpochMs
                    )
                }
            )
        }
        OperationResult.Success(payload.slotId)
    }

    suspend fun deleteSaveSlot(slotId: String): OperationResult<Unit> = withContext(Dispatchers.IO) {
        val slot = saveSlotDao.getById(slotId)
            ?: return@withContext OperationResult.Failure("Save slot not found.")
        database.withTransaction {
            worldStateDao.deleteById(slot.worldStateId)
        }
        OperationResult.Success(Unit)
    }
}
