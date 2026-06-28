package dev.samandar.propertymanager.data.local.dao


import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.samandar.propertymanager.data.local.entity.TenantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TenantDao {
    @Query("SELECT * FROM tenants")
    fun getAllTenants(): Flow<List<TenantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTenant(tenant: TenantEntity): Long

    @Query("SELECT * FROM tenants WHERE id = :id")
    suspend fun getTenantById(id: Int): TenantEntity?

    // QO'SHILDI: Update funksiyasi
    @Update
    suspend fun updateTenant(tenant: TenantEntity)

    // QO'SHILDI: Delete funksiyasi
    @Query("DELETE FROM tenants WHERE id = :id")
    suspend fun deleteTenantById(id: Int)
}