package dev.samandar.propertymanager.data.local.converter

import androidx.room.TypeConverter
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus

class Converters {
    @TypeConverter
    fun fromContractStatus(status: ContractStatus): String = status.name

    @TypeConverter
    fun toContractStatus(status: String): ContractStatus = ContractStatus.valueOf(status)

    @TypeConverter
    fun fromPaymentStatus(status: PaymentStatus): String = status.name

    @TypeConverter
    fun toPaymentStatus(status: String): PaymentStatus = PaymentStatus.valueOf(status)
}