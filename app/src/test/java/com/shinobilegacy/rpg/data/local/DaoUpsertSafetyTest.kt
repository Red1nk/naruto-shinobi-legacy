package com.shinobilegacy.rpg.data.local

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import com.shinobilegacy.rpg.data.local.dao.CharacterDao
import com.shinobilegacy.rpg.data.local.dao.SaveSlotDao
import com.shinobilegacy.rpg.data.local.dao.WorldStateDao
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Regression guard: Parent Room DAOs with ON DELETE CASCADE children MUST NEVER use
 * @Insert(onConflict = OnConflictStrategy.REPLACE), because SQLite REPLACE deletes
 * the existing row and cascades deletion to save_slots, characters, missions, and journals.
 * Always use @Upsert instead.
 */
class DaoUpsertSafetyTest {

    @Test
    fun parentDaos_neverUseInsertReplace() {
        val parentDaos = listOf(
            WorldStateDao::class.java,
            CharacterDao::class.java,
            SaveSlotDao::class.java
        )
        parentDaos.forEach { daoClass ->
            daoClass.declaredMethods.forEach { method ->
                val insert = method.getAnnotation(Insert::class.java)
                if (insert != null) {
                    assertFalse(
                        "${daoClass.simpleName}.${method.name} uses @Insert(REPLACE) which triggers ON DELETE CASCADE!",
                        insert.onConflict == OnConflictStrategy.REPLACE
                    )
                }
            }
        }
    }
}
