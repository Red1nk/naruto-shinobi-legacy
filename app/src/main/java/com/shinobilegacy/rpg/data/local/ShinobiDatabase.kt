package com.shinobilegacy.rpg.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shinobilegacy.rpg.data.local.dao.CharacterDao
import com.shinobilegacy.rpg.data.local.dao.CharacterProgressionDao
import com.shinobilegacy.rpg.data.local.dao.DeathRecordDao
import com.shinobilegacy.rpg.data.local.dao.DiscoveredLocationDao
import com.shinobilegacy.rpg.data.local.dao.FamilyDao
import com.shinobilegacy.rpg.data.local.dao.InventoryDao
import com.shinobilegacy.rpg.data.local.dao.JournalDao
import com.shinobilegacy.rpg.data.local.dao.KnownJutsuDao
import com.shinobilegacy.rpg.data.local.dao.MissionRecordDao
import com.shinobilegacy.rpg.data.local.dao.NpcDao
import com.shinobilegacy.rpg.data.local.dao.SaveSlotDao
import com.shinobilegacy.rpg.data.local.dao.WorldSimulationDao
import com.shinobilegacy.rpg.data.local.dao.WorldStateDao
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

@Database(
    entities = [
        WorldStateEntity::class,
        CharacterEntity::class,
        CharacterProgressionEntity::class,
        KnownJutsuEntity::class,
        DiscoveredLocationEntity::class,
        MissionRecordEntity::class,
        NpcStateEntity::class,
        NpcMemoryEntity::class,
        VillageStateEntity::class,
        WorldEventRecordEntity::class,
        CharacterOrganizationEntity::class,
        FamilyMemberEntity::class,
        InventoryItemEntity::class,
        SaveSlotEntity::class,
        DeathRecordEntity::class,
        JournalEntryEntity::class
    ],
    version = ShinobiDatabase.SCHEMA_VERSION,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class ShinobiDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao
    abstract fun worldStateDao(): WorldStateDao
    abstract fun characterDao(): CharacterDao
    abstract fun characterProgressionDao(): CharacterProgressionDao
    abstract fun knownJutsuDao(): KnownJutsuDao
    abstract fun discoveredLocationDao(): DiscoveredLocationDao
    abstract fun missionRecordDao(): MissionRecordDao
    abstract fun npcDao(): NpcDao
    abstract fun worldSimulationDao(): WorldSimulationDao
    abstract fun familyDao(): FamilyDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun deathRecordDao(): DeathRecordDao
    abstract fun journalDao(): JournalDao

    companion object {
        const val SCHEMA_VERSION = 12
        private const val DATABASE_NAME = "shinobi_legacy.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE characters ADD COLUMN gender TEXT NOT NULL DEFAULT 'Unspecified'")
                db.execSQL("ALTER TABLE characters ADD COLUMN appearanceDescription TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE characters ADD COLUMN personality TEXT NOT NULL DEFAULT 'Determined'")
                db.execSQL("ALTER TABLE characters ADD COLUMN birthplace TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE characters ADD COLUMN isCustomClan INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN customClanTradition TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE characters ADD COLUMN backgroundId TEXT NOT NULL DEFAULT 'ordinary_civilian'")
                db.execSQL("ALTER TABLE characters ADD COLUMN backgroundName TEXT NOT NULL DEFAULT 'Ordinary Civilian Family'")
                db.execSQL("ALTER TABLE characters ADD COLUMN familyHistory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE characters ADD COLUMN bloodlineId TEXT")
                db.execSQL("ALTER TABLE characters ADD COLUMN bloodlineStatus TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE characters ADD COLUMN villageReputation INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_progression` (
                        `characterId` TEXT NOT NULL,
                        `strength` INTEGER NOT NULL,
                        `speed` INTEGER NOT NULL,
                        `intelligence` INTEGER NOT NULL,
                        `perception` INTEGER NOT NULL,
                        `endurance` INTEGER NOT NULL,
                        `dexterity` INTEGER NOT NULL,
                        `chakraControl` INTEGER NOT NULL,
                        `ninjutsu` INTEGER NOT NULL,
                        `genjutsu` INTEGER NOT NULL,
                        `taijutsu` INTEGER NOT NULL,
                        `kenjutsu` INTEGER NOT NULL,
                        `shurikenjutsu` INTEGER NOT NULL,
                        `medicalNinjutsu` INTEGER NOT NULL,
                        `fuinjutsu` INTEGER NOT NULL,
                        `sensory` INTEGER NOT NULL,
                        `unspentAttributePoints` INTEGER NOT NULL,
                        `fatigue` INTEGER NOT NULL,
                        `injurySeverity` TEXT NOT NULL,
                        `recoveryDaysRemaining` INTEGER NOT NULL,
                        `primaryElement` TEXT,
                        `secondaryElement` TEXT,
                        `affinityDiscovered` INTEGER NOT NULL,
                        `activeMentorId` TEXT,
                        `mentorRelationship` INTEGER NOT NULL,
                        `totalTrainingSessions` INTEGER NOT NULL,
                        `lastTrainingType` TEXT,
                        `consecutiveSameTrainingCount` INTEGER NOT NULL,
                        `completedMissionsCount` INTEGER NOT NULL,
                        `academyGraduated` INTEGER NOT NULL,
                        PRIMARY KEY(`characterId`),
                        FOREIGN KEY(`characterId`) REFERENCES `characters`(`characterId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                // Backfill existing characters from Phase 1/2 saves with default Academy attributes
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `character_progression` (
                        `characterId`, `strength`, `speed`, `intelligence`, `perception`, `endurance`, `dexterity`, `chakraControl`,
                        `ninjutsu`, `genjutsu`, `taijutsu`, `kenjutsu`, `shurikenjutsu`, `medicalNinjutsu`, `fuinjutsu`, `sensory`,
                        `unspentAttributePoints`, `fatigue`, `injurySeverity`, `recoveryDaysRemaining`,
                        `primaryElement`, `secondaryElement`, `affinityDiscovered`, `activeMentorId`, `mentorRelationship`,
                        `totalTrainingSessions`, `lastTrainingType`, `consecutiveSameTrainingCount`, `completedMissionsCount`, `academyGraduated`
                    )
                    SELECT `characterId`, 10, 10, 10, 10, 10, 10, 10,
                           10, 8, 10, 6, 8, 5, 5, 6,
                           0, 0, 'NONE', 0,
                           NULL, NULL, 0, NULL, 0,
                           0, NULL, 0, 0, 0
                    FROM `characters`
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `known_jutsu` (
                        `characterId` TEXT NOT NULL,
                        `jutsuId` TEXT NOT NULL,
                        `masteryLevel` INTEGER NOT NULL,
                        `learnedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`characterId`, `jutsuId`),
                        FOREIGN KEY(`characterId`) REFERENCES `characters`(`characterId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_known_jutsu_characterId` ON `known_jutsu` (`characterId`)")
                // Grant starting Academy E-rank basics to existing characters
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `known_jutsu` (`characterId`, `jutsuId`, `masteryLevel`, `learnedAtEpochMs`)
                    SELECT `characterId`, 'academy_clone', 1, 0 FROM `characters`
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `known_jutsu` (`characterId`, `jutsuId`, `masteryLevel`, `learnedAtEpochMs`)
                    SELECT `characterId`, 'academy_substitution', 1, 0 FROM `characters`
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE characters ADD COLUMN currentLocationId TEXT NOT NULL DEFAULT 'konohagakure'")
                db.execSQL("ALTER TABLE characters ADD COLUMN isRogue INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN bountyRyo INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN wantedLevel INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE characters SET currentLocationId = villageId")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `discovered_locations` (
                        `worldStateId` TEXT NOT NULL,
                        `locationId` TEXT NOT NULL,
                        `discoveredAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`worldStateId`, `locationId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_discovered_locations_worldStateId` ON `discovered_locations` (`worldStateId`)")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `discovered_locations` (`worldStateId`, `locationId`, `discoveredAtEpochMs`)
                    SELECT `worldStateId`, `villageId`, 0 FROM `characters`
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mission_records` (
                        `recordId` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `missionId` TEXT NOT NULL,
                        `missionTitle` TEXT NOT NULL,
                        `rank` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `decisionTaken` TEXT NOT NULL,
                        `outcomeSummary` TEXT NOT NULL,
                        `inGameDate` TEXT NOT NULL,
                        `recordedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`),
                        FOREIGN KEY(`characterId`) REFERENCES `characters`(`characterId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mission_records_characterId` ON `mission_records` (`characterId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `npc_states` (
                        `worldStateId` TEXT NOT NULL,
                        `npcId` TEXT NOT NULL,
                        `ageYears` INTEGER NOT NULL,
                        `rank` TEXT NOT NULL,
                        `isAlive` INTEGER NOT NULL,
                        `statusNote` TEXT NOT NULL,
                        `friendship` INTEGER NOT NULL,
                        `trust` INTEGER NOT NULL,
                        `respect` INTEGER NOT NULL,
                        `rivalry` INTEGER NOT NULL,
                        `romance` INTEGER NOT NULL,
                        `hostility` INTEGER NOT NULL,
                        `isTeammate` INTEGER NOT NULL,
                        `isTeamSensei` INTEGER NOT NULL,
                        `teamSynergy` INTEGER NOT NULL,
                        PRIMARY KEY(`worldStateId`, `npcId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_npc_states_worldStateId` ON `npc_states` (`worldStateId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `npc_memories` (
                        `memoryId` TEXT NOT NULL,
                        `worldStateId` TEXT NOT NULL,
                        `npcId` TEXT NOT NULL,
                        `memoryType` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `inGameDate` TEXT NOT NULL,
                        `recordedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`memoryId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_npc_memories_worldStateId` ON `npc_memories` (`worldStateId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_npc_memories_npcId` ON `npc_memories` (`npcId`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `village_states` (
                        `worldStateId` TEXT NOT NULL,
                        `villageId` TEXT NOT NULL,
                        `villageName` TEXT NOT NULL,
                        `leaderTitle` TEXT NOT NULL,
                        `politicalTension` INTEGER NOT NULL,
                        `militaryStrength` INTEGER NOT NULL,
                        `resources` INTEGER NOT NULL,
                        `securityLevel` INTEGER NOT NULL,
                        `allianceStatus` TEXT NOT NULL,
                        PRIMARY KEY(`worldStateId`, `villageId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_village_states_worldStateId` ON `village_states` (`worldStateId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `world_event_records` (
                        `recordId` TEXT NOT NULL,
                        `worldStateId` TEXT NOT NULL,
                        `templateId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `affectedVillageName` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `inGameDate` TEXT NOT NULL,
                        `recordedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_world_event_records_worldStateId` ON `world_event_records` (`worldStateId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_organizations` (
                        `characterId` TEXT NOT NULL,
                        `organizationId` TEXT NOT NULL,
                        `joinedAtInGameDate` TEXT NOT NULL,
                        `joinedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`characterId`, `organizationId`),
                        FOREIGN KEY(`characterId`) REFERENCES `characters`(`characterId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_character_organizations_characterId` ON `character_organizations` (`characterId`)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `family_members` (
                        `memberId` TEXT NOT NULL,
                        `worldStateId` TEXT NOT NULL,
                        `parentCharacterId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `relation` TEXT NOT NULL,
                        `clanName` TEXT NOT NULL,
                        `bloodlineId` TEXT,
                        `ageYears` INTEGER NOT NULL,
                        `birthInGameDate` TEXT NOT NULL,
                        `legacyNote` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`memberId`),
                        FOREIGN KEY(`worldStateId`) REFERENCES `world_states`(`worldStateId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_family_members_worldStateId` ON `family_members` (`worldStateId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_family_members_parentCharacterId` ON `family_members` (`parentCharacterId`)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `inventory_items` (
                        `characterId` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `isEquipped` INTEGER NOT NULL,
                        PRIMARY KEY(`characterId`, `itemId`),
                        FOREIGN KEY(`characterId`) REFERENCES `characters`(`characterId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_items_characterId` ON `inventory_items` (`characterId`)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `npc_states` ADD COLUMN `lastInteractedAbsDay` INTEGER NOT NULL DEFAULT -999")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `character_progression` ADD COLUMN `trainingAllowance` INTEGER NOT NULL DEFAULT 6")
            }
        }

        fun build(context: Context): ShinobiDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ShinobiDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
                    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
                    MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12
                )
                .build()
        }
    }
}
