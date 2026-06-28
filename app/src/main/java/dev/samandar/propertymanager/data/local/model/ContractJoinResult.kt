package dev.samandar.propertymanager.data.local.model

import androidx.room.Embedded
import dev.samandar.propertymanager.data.local.entity.ContractEntity

// data/local/model/ContractJoinResult.kt
data class ContractJoinResult(
    @Embedded val contract: ContractEntity,
    val roomNumber: String,
    val tenantName: String,
    val tenantPhotoPath: String?
)