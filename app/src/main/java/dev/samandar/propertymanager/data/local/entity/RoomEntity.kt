package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
/*

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val number: String,
    val capacity: Int,
    val pricePerMonth: Double
)
*/

enum class RoomCategory { ECONOMY, STANDARD, LUXURY }

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val number: String,
    val floor: Int, // 1 yoki 2
    val category: RoomCategory
)

@Entity(tableName = "room_tariffs")
data class RoomTariffEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roomId: Int, // Foreign Key: rooms(id)
    val price: Double,
    val capacity: Int, // Ushbu tarifdagi jami joylar
    val occupiedCount: Int = 0, // Nechta joy bandligi
    val isParted: Boolean = false // Bo'linganmi?
)