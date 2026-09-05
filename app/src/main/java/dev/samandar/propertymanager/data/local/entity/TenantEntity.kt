package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
/*


@Entity(tableName = "tenants")
data class TenantEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fullName: String,
    val phoneNumber: String,
    val documentInfo: String,
    val birthDate: Long,
    val photoPath: String? = null,
    val telegramUsername: String? = null  // ← yangi

)
*/


@Entity(
    tableName = "tenants",
    foreignKeys = [ForeignKey(
        entity = HouseEntity::class,
        parentColumns = ["id"],
        childColumns = ["houseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("houseId")]
)
data class TenantEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val houseId: Int, // Bog'lanish
    val fullName: String,
    val phoneNumber: String,
    val documentInfo: String,
    val birthDate: Long,
    val photoPath: String? = null,
    val telegramUsername: String? = null
)