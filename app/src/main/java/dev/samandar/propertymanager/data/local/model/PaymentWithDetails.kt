package dev.samandar.propertymanager.data.local.model

import androidx.room.Embedded
import dev.samandar.propertymanager.data.local.entity.PaymentEntity

// data/local/model/PaymentWithDetails.kt
data class PaymentWithDetails(
    @Embedded val payment: PaymentEntity,
    val tenantName: String,
    val roomNumber: String,
    val tenantPhoto: String? // Agar tenant jadvalida rasm bo'lsa
)