package dev.samandar.propertymanager.data.local.dao


import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.samandar.propertymanager.data.local.entity.TenantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TenantDao {
    @Query("SELECT * FROM tenants WHERE houseId = :houseId ORDER BY fullName ASC")
    fun getAllTenants(houseId: Int): Flow<List<TenantEntity>>

    @Query("SELECT * FROM tenants WHERE id = :id AND houseId = :houseId LIMIT 1")
    suspend fun getTenantById(id: Int, houseId: Int): TenantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTenant(tenant: TenantEntity): Long

    @Update
    suspend fun updateTenant(tenant: TenantEntity)

    @Delete
    suspend fun deleteTenant(tenant: TenantEntity)

    @Query("DELETE FROM tenants WHERE id = :id AND houseId = :houseId")
    suspend fun deleteTenantById(id: Int, houseId: Int)
}