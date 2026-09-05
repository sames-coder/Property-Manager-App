package dev.samandar.propertymanager.data.local.converter

import androidx.room.TypeConverter
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus

class Converters {
    @TypeConverter
    fun fromContractStatus(status: ContractStatus): String = status.name
}