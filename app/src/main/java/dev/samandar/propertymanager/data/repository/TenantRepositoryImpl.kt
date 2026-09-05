package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.TenantDao
import dev.samandar.propertymanager.data.mapper.toDomain
import dev.samandar.propertymanager.data.mapper.toEntity
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class TenantRepositoryImpl @Inject constructor(
    private val dao: TenantDao,
) : TenantRepository {

    // Bazadan kelgan Entity ro'yxatini fon rejimida Domain modeliga o'girish
    override fun getAllTenants(houseId: Int): Flow<List<TenantDomain>> =
        dao.getAllTenants(houseId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getTenantById(id: Int, houseId: Int): TenantDomain? =
        dao.getTenantById(id, houseId)?.toDomain()

    override suspend fun addTenant(tenant: TenantDomain): Long =
        dao.insertTenant(tenant.toEntity())

    override suspend fun updateTenant(tenant: TenantDomain) =
        dao.updateTenant(tenant.toEntity())

    override suspend fun deleteTenant(id: Int, houseId: Int) =
        dao.deleteTenantById(id, houseId)
}