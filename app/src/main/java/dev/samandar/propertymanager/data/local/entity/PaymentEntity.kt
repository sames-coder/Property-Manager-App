package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(entity = ContractEntity::class, parentColumns = ["id"], childColumns = ["contractId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("contractId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contractId: Int,
    val amount: Double,
    val paymentDate: Long,
    val status: String,
    val note: String,
    val isPaid: Boolean,
    val year: Int,
    val month: Int
)
*/

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(entity = HouseEntity::class, parentColumns = ["id"], childColumns = ["houseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ContractEntity::class, parentColumns = ["id"], childColumns = ["contractId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("houseId"), Index("contractId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val houseId: Int, // Bog'lanish
    val contractId: Int,
    val amount: Double,
    val paymentDate: Long,
    val status: String,
    val note: String,
    val isPaid: Boolean,
    val year: Int,
    val month: Int,

    val fineAmount: Double,       // 20,000 (jarima summasi)
    val delayDays: Int,           // 2 (necha kun kechikkani)
    val totalToPay: Double,       // 720,000 (avtomatik hisoblab yoziladi)
)
