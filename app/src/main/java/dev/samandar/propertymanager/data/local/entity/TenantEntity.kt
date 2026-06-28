package dev.samandar.propertymanager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey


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