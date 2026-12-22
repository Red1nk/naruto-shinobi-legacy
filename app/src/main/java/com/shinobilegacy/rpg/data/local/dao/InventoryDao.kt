package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.InventoryItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items WHERE characterId = :characterId AND quantity > 0 ORDER BY isEquipped DESC, itemId ASC")
    fun observeForCharacter(characterId: String): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE characterId = :characterId AND quantity > 0")
    suspend fun getForCharacter(characterId: String): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_items WHERE characterId = :characterId AND itemId = :itemId LIMIT 1")
    suspend fun getItem(characterId: String, itemId: String): InventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<InventoryItemEntity>)

    @Query("DELETE FROM inventory_items WHERE characterId = :characterId AND itemId = :itemId")
    suspend fun deleteItem(characterId: String, itemId: String)
}
