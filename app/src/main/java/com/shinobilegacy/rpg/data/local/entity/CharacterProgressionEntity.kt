package com.shinobilegacy.rpg.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.ChakraElement
import com.shinobilegacy.rpg.domain.model.InjurySeverity
import com.shinobilegacy.rpg.domain.model.TrainingType

@Entity(
    tableName = "character_progression",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["characterId"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CharacterProgressionEntity(
    @PrimaryKey val characterId: String,
    // Core Attributes (7 + 3 vitals in CharacterEntity = 10 total)
    val strength: Int = 10,
    val speed: Int = 10,
    val intelligence: Int = 10,
    val perception: Int = 10,
    val endurance: Int = 10,
    val dexterity: Int = 10,
    val chakraControl: Int = 10,
    // Specialized Proficiencies (8 total)
    val ninjutsu: Int = 10,
    val genjutsu: Int = 8,
    val taijutsu: Int = 10,
    val kenjutsu: Int = 6,
    val shurikenjutsu: Int = 8,
    val medicalNinjutsu: Int = 5,
    val fuinjutsu: Int = 5,
    val sensory: Int = 6,
    // Progression, Fatigue, Injury, Elements, Mentorship
    val unspentAttributePoints: Int = 0,
    val fatigue: Int = 0,
    val injurySeverity: InjurySeverity = InjurySeverity.NONE,
    val recoveryDaysRemaining: Int = 0,
    val primaryElement: ChakraElement? = null,
    val secondaryElement: ChakraElement? = null,
    val affinityDiscovered: Boolean = false,
    val activeMentorId: String? = null,
    val mentorRelationship: Int = 0,
    val totalTrainingSessions: Int = 0,
    val lastTrainingType: TrainingType? = null,
    val consecutiveSameTrainingCount: Int = 0,
    val completedMissionsCount: Int = 0,
    val academyGraduated: Boolean = false,
    @ColumnInfo(defaultValue = "6")
    val trainingAllowance: Int = 6
)
