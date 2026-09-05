package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.House
import dev.samandar.propertymanager.ui.screens.houseDashboard.DashboardOverview
import dev.samandar.propertymanager.ui.screens.houseDashboard.HouseStats
import kotlinx.coroutines.flow.Flow

interface HouseRepository {

    // Barcha uylarni oqim (Flow) ko'rinishida olish (Dashboard avtomatik yangilanishi uchun)
    fun getAllHouses(): Flow<List<House>>

    // Tanlangan uyni ID bo'yicha olish
    suspend fun getHouseById(houseId: Int): House?

    // Yangi uy qo'shish (ID qaytaradi)
    suspend fun insertHouse(house: House): Long

    // Uy ma'lumotlarini tahrirlash
    suspend fun updateHouse(house: House)

    // Uyni o'chirish
    suspend fun deleteHouse(house: House)


    /** Filiallar ro'yxati + har biri uchun xona/ijarachi/bandlik statistikasi. */
    fun getHousesWithStats(): Flow<List<HouseStats>>

    /** Umumiy (barcha filiallar) dashboard ko'rsatkichlari. */
    fun getDashboardOverview(): Flow<DashboardOverview>
}