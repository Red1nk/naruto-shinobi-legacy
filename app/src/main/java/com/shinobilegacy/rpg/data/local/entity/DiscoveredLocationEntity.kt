package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "discovered_locations",
    primaryKeys = ["worldStateId", "locationId"],
    foreignKeys = [
        ForeignKey(
            entity = WorldStateEntity::class,
            parentColumns = ["worldStateId"],
            childColumns = ["worldStateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["worldStateId"])]
)
data class DiscoveredLocationEntity(
    val worldStateId: String,
    val locationId: String,
    val discoveredAtEpochMs: Long
)
