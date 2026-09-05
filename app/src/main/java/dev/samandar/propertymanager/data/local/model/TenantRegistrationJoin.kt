package dev.samandar.propertymanager.data.local.model


data class TenantRegistrationJoin(
    val tenantId: Int,
    val fullName: String,
    val photoPath: String?,
    val contractId: Int,
    val isRegistered: Int, // Room uchun Int
    val regStartDate: Long?,
    val regEndDate: Long?
)
