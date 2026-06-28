package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.TenantDomain
import kotlinx.coroutines.flow.Flow

interface TenantRepository {
    fun getAllTenants(): Flow<List<TenantDomain>>
    suspend fun getTenantById(id: Int): TenantDomain?
    suspend fun addTenant(tenant: TenantDomain): Long
    suspend fun updateTenant(tenant: TenantDomain)
    suspend fun deleteTenant(id: Int)
}