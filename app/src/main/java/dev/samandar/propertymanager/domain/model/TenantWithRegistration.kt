package dev.samandar.propertymanager.domain.model


import dev.samandar.propertymanager.domain.model.RegistrationStatus

data class TenantWithRegistration(
    val tenantId: Int,
    val fullName: String,
    val photoPath: String?,
    val contractId: Int,
    val isRegistered: Boolean,
    val regStartDate: Long?,
    val regEndDate: Long?
) {
    val regStatus: RegistrationStatus
        get() = when {
            !isRegistered -> RegistrationStatus.NOT_REGISTERED
            regEndDate != null && regEndDate < System.currentTimeMillis() -> RegistrationStatus.EXPIRED
            else -> RegistrationStatus.ACTIVE
        }
}