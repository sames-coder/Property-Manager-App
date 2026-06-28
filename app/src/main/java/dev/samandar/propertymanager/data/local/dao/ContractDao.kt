package dev.samandar.propertymanager.data.local.dao

import androidx.room.*
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.model.ContractJoinResult
import dev.samandar.propertymanager.data.local.model.ContractWithPayments
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ContractDao {
    // 1. Faqat aktiv kontraktlar
    @Query("""
    SELECT contracts.*, rooms.number as roomNumber, tenants.fullName as tenantName, tenants.photoPath as tenantPhotoPath
    FROM contracts 
    INNER JOIN rooms ON contracts.roomId = rooms.id 
    INNER JOIN tenants ON contracts.tenantId = tenants.id 
    WHERE contracts.status = 'ACTIVE'
""")
    fun getActiveContracts(): Flow<List<ContractJoinResult>>

    // 2. Barcha kontraktlar (Join bilan)
    @Query("""
        SELECT contracts.*, rooms.number as roomNumber, tenants.fullName as tenantName,tenants.photoPath AS tenantPhotoPath
        FROM contracts 
        INNER JOIN rooms ON contracts.roomId = rooms.id 
        INNER JOIN tenants ON contracts.tenantId = tenants.id
    """)
    fun getAllContracts(): Flow<List<ContractJoinResult>>



    // 3. ID bo'yicha olish (Entity qaytaradi, Repository'da toDomain() qilamiz)
    @Query("SELECT * FROM contracts WHERE id = :id")
    suspend fun getContractById(id: Int): ContractEntity?

    @Query("SELECT * FROM contracts WHERE tenantId = :tenantId")
    suspend fun getContractsByTenantId(tenantId: Int): List<ContractEntity>

    @Query("SELECT COUNT(*) FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE'")
    suspend fun getActiveContractCountForRoom(roomId: Int): Int



    // Data/Local/Dao/ContractDao.kt
    @Transaction
    @Query("SELECT * FROM contracts")
    fun getContractsWithPayments(): Flow<List<ContractWithPayments>>


    @Query("""
    SELECT rooms.number FROM contracts 
    INNER JOIN rooms ON contracts.roomId = rooms.id 
    WHERE contracts.id = :contractId
""")
    suspend fun getRoomNumberByContractId(contractId: Int): String?


    @Query("""
    SELECT 
        c.*,
        r.number AS roomNumber,
        t.fullName AS tenantName
    FROM contracts c
    INNER JOIN rooms r ON c.roomId = r.id
    INNER JOIN tenants t ON c.tenantId = t.id
    WHERE c.status = 'ACTIVE'
      AND c.checkInDate <= :monthEnd
      AND (c.endDate IS NULL OR c.endDate >= :monthStart)
""")
    fun getContractsActiveInRange(
        monthStart: Long,
        monthEnd: Long
    ): Flow<List<ContractJoinResult>>
// ContractJoinResult — mavjud JOIN modeli (getActiveContracts da ishlatiladigan)


    @Query("""
    SELECT COUNT(*) FROM contracts
    WHERE roomId = :roomId
      AND status = 'ACTIVE'
      AND checkInDate <= :monthEnd
      AND (endDate IS NULL OR endDate >= :monthStart)
""")
    suspend fun getContractCountForRoomInRange(
        roomId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int



    @Query("SELECT * FROM contracts WHERE status = :status")
    suspend fun getContractsByStatus(status: ContractStatus = ContractStatus.ACTIVE): List<ContractEntity>

    // 2. Yoki yanada professionalroq:
    // Agar contract hali tugamagan bo'lsa (endDate NULL yoki bugungi kundan katta)
    @Query("""
        SELECT * FROM contracts 
        WHERE status = 'ACTIVE' 
        AND (endDate IS NULL OR endDate >= :currentDate)
    """)
    suspend fun getAllActiveContracts(currentDate: Long = System.currentTimeMillis()): List<ContractEntity>


    @Query("""
    SELECT * FROM contracts 
    WHERE checkInDate <= :monthEnd 
    AND (endDate >= :monthStart OR endDate IS NULL)
    AND status = 'ACTIVE' = 1
""")
    suspend fun getActiveContractsForMonth(monthStart: Long, monthEnd: Long): List<ContractEntity>


    // 4. Qo'shish
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContract(contract: ContractEntity): Long

    // 5. Statusni yangilash (Statusni string sifatida qabul qilamiz)
    @Query("UPDATE contracts SET status = :newStatus WHERE id = :id")
    suspend fun updateStatus(id: Int, newStatus: String)

    // endDate ham yangilanadi
    @Query("UPDATE contracts SET status = :newStatus, endDate = :endDate WHERE id = :id")
    suspend fun updateStatusAndEndDate(id: Int, newStatus: String, endDate: Long)

    // 6. O'chirish
    @Query("DELETE FROM contracts WHERE id = :id")
    suspend fun deleteContractById(id: Int)



    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun deleteRoomById(roomId: Int)

    @Update
    suspend fun updateContract(contract: ContractEntity)



    @Query("""
        SELECT COUNT(*) FROM contracts
        WHERE tariffId = :tariffId
        AND checkInDate <= :monthEnd
        AND endDate >= :monthStart
    """)
    suspend fun getContractCountForTariffInRange(
        tariffId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int
}