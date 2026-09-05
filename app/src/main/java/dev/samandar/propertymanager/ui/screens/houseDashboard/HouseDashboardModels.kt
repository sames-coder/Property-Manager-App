package dev.samandar.propertymanager.ui.screens.houseDashboard

import dev.samandar.propertymanager.domain.model.House

/**
 * Bitta filial uchun bitta JOIN so'rovi bilan hisoblangan statistika.
 * N+1 muammosi yo'q — barcha raqamlar HouseDao.getHousesWithStats() ichida
 * bitta so'rov orqali keladi.
 */
data class HouseStats(
    val house: House,
    val roomCount: Int,
    val totalCapacity: Int,
    val occupiedCapacity: Int,
    val tenantCount: Int,
) {
    val occupancyPercent: Int
        get() = if (totalCapacity == 0) 0 else (occupiedCapacity * 100) / totalCapacity
}

/** Barcha filiallar bo'yicha umumiy (dashboard) ko'rsatkichlar. */
data class DashboardOverview(
    val monthlyRevenue: Double,
    val totalDebt: Double,
    val totalRooms: Int,
    val occupiedRooms: Int,
) {
    val occupiedRoomsPercent: Int
        get() = if (totalRooms == 0) 0 else (occupiedRooms * 100) / totalRooms
}