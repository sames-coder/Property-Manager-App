package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey




@Entity(
    tableName = "contracts",
    foreignKeys = [
        ForeignKey(entity = HouseEntity::class, parentColumns = ["id"], childColumns = ["houseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = RoomEntity::class, parentColumns = ["id"], childColumns = ["roomId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = TenantEntity::class, parentColumns = ["id"], childColumns = ["tenantId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("houseId"), Index("roomId"), Index("tenantId")]
)
data class ContractEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val houseId: Int, // Bog'lanish
    val roomId: Int?,
    val tariffId: Int,
    val tenantId: Int,
    val checkInDate: Long,
    val endDate: Long?,
    val status: String,
    val agreedPrice: Double,

    // Propiska maydonlari
    val isRegistered: Int = 0, // 0 = false, 1 = true
    val regStartDate: Long? = null,
    val regEndDate: Long? = null
)