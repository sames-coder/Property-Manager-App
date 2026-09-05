package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RoomCategory { ECONOMY, STANDARD, LUXURY }



@Entity(
    tableName = "rooms",
    foreignKeys = [ForeignKey(
        entity = HouseEntity::class,
        parentColumns = ["id"],
        childColumns = ["houseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("houseId")]
)
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val houseId: Int, // Bog'lanish
    val number: String,
    val floor: Int,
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