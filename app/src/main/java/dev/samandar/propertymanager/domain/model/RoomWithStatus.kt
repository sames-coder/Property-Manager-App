package dev.samandar.propertymanager.domain.model

data class RoomWithStatus(
    val room: RoomDomain,
    val activeTenantCount: Int,
    val activeTenantsByTariff: Map<Int, Int>
)