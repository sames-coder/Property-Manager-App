package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.TenantDao
import dev.samandar.propertymanager.data.mapper.*
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.flow.*
import javax.inject.Inject

class TenantRepositoryImpl @Inject constructor(private val dao: TenantDao) : TenantRepository {
    override fun getAllTenants() = dao.getAllTenants().map { it.map { e -> e.toDomain() } }
    override suspend fun getTenantById(id: Int) = dao.getTenantById(id)?.toDomain()
    override suspend fun addTenant(tenant: TenantDomain) = dao.insertTenant(tenant.toEntity())
    override suspend fun updateTenant(tenant: TenantDomain) = dao.updateTenant(tenant.toEntity())
    override suspend fun deleteTenant(id: Int) = dao.deleteTenantById(id)
}