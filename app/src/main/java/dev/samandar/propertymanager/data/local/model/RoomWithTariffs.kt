package dev.samandar.propertymanager.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import dev.samandar.propertymanager.data.local.entity.RoomEntity
import dev.samandar.propertymanager.data.local.entity.RoomTariffEntity

data class RoomWithTariffs(
    @Embedded val room: RoomEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "roomId"
    )
    val tariffs: List<RoomTariffEntity>
)


data class TariffWithCount(
    val id: Int,
    val roomId: Int,
    val price: Double,
    val capacity: Int,
    val isParted: Boolean,
    val occupiedCount: Int  // contracts dan hisoblangan
)