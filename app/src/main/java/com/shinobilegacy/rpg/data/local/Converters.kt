package com.shinobilegacy.rpg.data.local

import androidx.room.TypeConverter
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.FamilyRelation
import com.shinobilegacy.rpg.domain.model.InjurySeverity
import com.shinobilegacy.rpg.domain.model.JournalCategory
import com.shinobilegacy.rpg.domain.model.MissionRank
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.model.NpcMemoryType
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus
import com.shinobilegacy.rpg.domain.model.Season
import com.shinobilegacy.rpg.domain.model.TrainingType
import com.shinobilegacy.rpg.domain.model.WorldEventCategory

class Converters {
    @TypeConverter
    fun fromNinjaRank(value: NinjaRank): String = value.name

    @TypeConverter
    fun toNinjaRank(value: String): NinjaRank = NinjaRank.valueOf(value)

    @TypeConverter
    fun fromSaveSlotStatus(value: SaveSlotStatus): String = value.name

    @TypeConverter
    fun toSaveSlotStatus(value: String): SaveSlotStatus = SaveSlotStatus.valueOf(value)

    @TypeConverter
    fun fromSeason(value: Season): String = value.name

    @TypeConverter
    fun toSeason(value: String): Season = Season.valueOf(value)

    @TypeConverter
    fun fromJournalCategory(value: JournalCategory): String = value.name

    @TypeConverter
    fun toJournalCategory(value: String): JournalCategory = JournalCategory.valueOf(value)

    @TypeConverter
    fun fromBloodlineStatus(value: BloodlineStatus): String = value.name

    @TypeConverter
    fun toBloodlineStatus(value: String): BloodlineStatus = BloodlineStatus.valueOf(value)

    @TypeConverter
    fun fromChakraElement(value: ChakraElement?): String? = value?.name

    @TypeConverter
    fun toChakraElement(value: String?): ChakraElement? = value?.let { ChakraElement.valueOf(it) }

    @TypeConverter
    fun fromInjurySeverity(value: InjurySeverity): String = value.name

    @TypeConverter
    fun toInjurySeverity(value: String): InjurySeverity = InjurySeverity.valueOf(value)

    @TypeConverter
    fun fromTrainingType(value: TrainingType?): String? = value?.name

    @TypeConverter
    fun toTrainingType(value: String?): TrainingType? = value?.let { TrainingType.valueOf(it) }

    @TypeConverter
    fun fromMissionRank(value: MissionRank): String = value.name

    @TypeConverter
    fun toMissionRank(value: String): MissionRank = MissionRank.valueOf(value)

    @TypeConverter
    fun fromMissionStatus(value: MissionStatus): String = value.name

    @TypeConverter
    fun toMissionStatus(value: String): MissionStatus = MissionStatus.valueOf(value)

    @TypeConverter
    fun fromNpcMemoryType(value: NpcMemoryType): String = value.name

    @TypeConverter
    fun toNpcMemoryType(value: String): NpcMemoryType = NpcMemoryType.valueOf(value)

    @TypeConverter
    fun fromWorldEventCategory(value: WorldEventCategory): String = value.name

    @TypeConverter
    fun toWorldEventCategory(value: String): WorldEventCategory = WorldEventCategory.valueOf(value)

    @TypeConverter
    fun fromFamilyRelation(value: FamilyRelation): String = value.name

    @TypeConverter
    fun toFamilyRelation(value: String): FamilyRelation = FamilyRelation.valueOf(value)
}
