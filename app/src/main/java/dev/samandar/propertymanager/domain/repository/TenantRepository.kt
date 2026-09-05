package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.TenantDomain
import kotlinx.coroutines.flow.Flow


interface TenantRepository {
    // Tanlangan xonadonga (houseId) tegishli barcha ijarachilarni oqim sifatida olish
    fun getAllTenants(houseId: Int): Flow<List<TenantDomain>>

    // Bitta ijarachini ID va xonadon ID bo'yicha olish (Xavfsizlik uchun)
    suspend fun getTenantById(id: Int, houseId: Int): TenantDomain?

    // Yangi ijarachi qo'shish
    suspend fun addTenant(tenant: TenantDomain): Long

    // Ijarachi ma'lumotlarini yangilash
    suspend fun updateTenant(tenant: TenantDomain)

    // Ijarachini xavfsiz o'chirish
    suspend fun deleteTenant(id: Int, houseId: Int)
}