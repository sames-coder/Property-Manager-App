package dev.samandar.propertymanager.data.local.dao

import androidx.room.*
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.model.ContractJoinResult
import dev.samandar.propertymanager.data.local.model.ContractWithPayments
import dev.samandar.propertymanager.data.local.model.TenantRegistrationJoin
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import kotlinx.coroutines.flow.Flow



data class ActiveContractDebtRow(
    val contractId: Int,
    val checkInDate: Long,
    val agreedPrice: Double,
    val totalPaid: Double,
)

@Dao
interface ContractDao {

    // 1. Faqat aktiv kontraktlar
    @Query("""
        SELECT c.*, r.number as roomNumber, t.fullName as tenantName, t.photoPath as tenantPhotoPath
        FROM contracts c
        INNER JOIN rooms r ON c.roomId = r.id 
        INNER JOIN tenants t ON c.tenantId = t.id 
        WHERE c.status = 'ACTIVE' AND c.houseId = :houseId
        ORDER BY c.checkInDate DESC
    """)
    fun getActiveContracts(houseId: Int): Flow<List<ContractJoinResult>>

    // 2. Barcha kontraktlar (Join bilan)
    @Query("""
        SELECT c.*, r.number as roomNumber, t.fullName as tenantName, t.photoPath as tenantPhotoPath
        FROM contracts c
        INNER JOIN rooms r ON c.roomId = r.id 
        INNER JOIN tenants t ON c.tenantId = t.id
        WHERE c.houseId = :houseId
        ORDER BY c.id DESC
    """)
    fun getAllContracts(houseId: Int): Flow<List<ContractJoinResult>>

    // 3. ID bo'yicha olish
    @Query("SELECT * FROM contracts WHERE id = :id AND houseId = :houseId LIMIT 1")
    suspend fun getContractById(id: Int, houseId: Int): ContractEntity?

    @Query("SELECT * FROM contracts WHERE tenantId = :tenantId AND houseId = :houseId")
    suspend fun getContractsByTenantId(tenantId: Int, houseId: Int): List<ContractEntity>

    @Query("SELECT COUNT(*) FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE' AND houseId = :houseId")
    suspend fun getActiveContractCountForRoom(roomId: Int, houseId: Int): Int

    @Transaction
    @Query("SELECT * FROM contracts WHERE houseId = :houseId")
    fun getContractsWithPayments(houseId: Int): Flow<List<ContractWithPayments>>

    @Query("""
        SELECT r.number FROM contracts c
        INNER JOIN rooms r ON c.roomId = r.id 
        WHERE c.id = :contractId AND c.houseId = :houseId
    """)
    suspend fun getRoomNumberByContractId(contractId: Int, houseId: Int): String?

    @Query("""
        SELECT c.*, r.number AS roomNumber, t.fullName AS tenantName, t.photoPath AS tenantPhotoPath
        FROM contracts c
        INNER JOIN rooms r ON c.roomId = r.id
        INNER JOIN tenants t ON c.tenantId = t.id
        WHERE c.status = 'ACTIVE'
          AND c.houseId = :houseId
          AND c.checkInDate <= :monthEnd
          AND (c.endDate IS NULL OR c.endDate >= :monthStart)
        ORDER BY c.checkInDate DESC
    """)
    fun getContractsActiveInRange(
        monthStart: Long,
        monthEnd: Long,
        houseId: Int
    ): Flow<List<ContractJoinResult>>

    @Query("""
        SELECT COUNT(*) FROM contracts
        WHERE roomId = :roomId
          AND status = 'ACTIVE'
          AND houseId = :houseId
          AND checkInDate <= :monthEnd
          AND (endDate IS NULL OR endDate >= :monthStart)
    """)
    suspend fun getContractCountForRoomInRange(
        roomId: Int,
        monthStart: Long,
        monthEnd: Long,
        houseId: Int
    ): Int

    @Query("SELECT * FROM contracts WHERE status = :status AND houseId = :houseId")
    suspend fun getContractsByStatus(status: ContractStatus, houseId: Int): List<ContractEntity>

    @Query("""
        SELECT * FROM contracts 
        WHERE status = 'ACTIVE' 
        AND houseId = :houseId
        AND (endDate IS NULL OR endDate >= :currentDate)
    """)
    suspend fun getAllActiveContracts(currentDate: Long, houseId: Int): List<ContractEntity>

    @Query("""
        SELECT * FROM contracts 
        WHERE checkInDate <= :monthEnd 
        AND (endDate >= :monthStart OR endDate IS NULL)
        AND status = 'ACTIVE'
        AND houseId = :houseId
    """)
    suspend fun getActiveContractsForMonth(monthStart: Long, monthEnd: Long, houseId: Int): List<ContractEntity>

    @Query("""
        SELECT COUNT(*) FROM contracts
        WHERE tariffId = :tariffId
        AND houseId = :houseId
        AND checkInDate <= :monthEnd
        AND endDate >= :monthStart
    """)
    suspend fun getContractCountForTariffInRange(
        tariffId: Int,
        monthStart: Long,
        monthEnd: Long,
        houseId: Int
    ): Int

    // ── Yozish va O'zgartirish (CUD amallari) ──────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContract(contract: ContractEntity): Long

    @Update
    suspend fun updateContract(contract: ContractEntity)

    @Query("UPDATE contracts SET status = :newStatus WHERE id = :id AND houseId = :houseId")
    suspend fun updateStatus(id: Int, newStatus: String, houseId: Int)

    @Query("UPDATE contracts SET status = :newStatus, endDate = :endDate WHERE id = :id AND houseId = :houseId")
    suspend fun updateStatusAndEndDate(id: Int, newStatus: String, endDate: Long, houseId: Int)

    @Query("DELETE FROM contracts WHERE id = :id AND houseId = :houseId")
    suspend fun deleteContractById(id: Int, houseId: Int)

    @Query("DELETE FROM rooms WHERE id = :roomId AND houseId = :houseId")
    suspend fun deleteRoomById(roomId: Int, houseId: Int)








    // Propiskaga qo'yilmaganlar
    @Query("SELECT * FROM contracts WHERE isRegistered = 0")
    fun getUnregisteredContracts(): Flow<List<ContractEntity>>

    // Aktiv propiskadagilar (muddat hali kelmagan yoki bugun)
    @Query("SELECT * FROM contracts WHERE isRegistered = 1 AND regEndDate >= :now")
    fun getActiveRegistrationContracts(now: Long): Flow<List<ContractEntity>>

    // Propiska muddati o'tib ketganlar
    @Query("SELECT * FROM contracts WHERE isRegistered = 1 AND regEndDate < :now")
    fun getExpiredRegistrationContracts(now: Long): Flow<List<ContractEntity>>


    // --- 2. Yozish va Yangilash (Write / Update) ---

    @Query("SELECT * FROM contracts WHERE id = :id LIMIT 1")
    suspend fun getContractById(id: Int): ContractEntity?

    // 2. Oddiy @Update (bu Room uchun "o'zgarish bo'ldi" degan eng kuchli signal)
    @Update
    suspend fun update(contract: ContractEntity)

    // 3. Optimal va Reaktiv "updateRegistration"
    @Transaction
    suspend fun updateRegistration(contractId: Int, startDate: Long, endDate: Long) {
        val contract = getContractById(contractId)
        contract?.let {
            val updated = it.copy(
                isRegistered = 1,
                regStartDate = startDate,
                regEndDate = endDate
            )
            update(updated) // Mana shu yerda Room kuzatuvchilarga signal yuboradi
        }
    }

    // 4. Optimal va Reaktiv "clearRegistration"
    @Transaction
    suspend fun clearRegistration(contractId: Int) {
        val contract = getContractById(contractId)
        contract?.let {
            val cleared = it.copy(
                isRegistered = 0,
                regStartDate = null,
                regEndDate = null
            )
            update(cleared)
        }
    }


    // 1. Aktivlar (houseId bo'yicha)
    @Query("""
    SELECT t.id AS tenantId, t.fullName, t.photoPath, c.id AS contractId, 
           c.isRegistered, c.regStartDate, c.regEndDate
    FROM tenants t
    INNER JOIN contracts c ON t.id = c.tenantId
    WHERE c.isRegistered = 1 
      AND c.regEndDate >= :now
      AND c.houseId = :houseId
    ORDER BY c.regEndDate ASC
""")
    fun getActiveTenants(now: Long, houseId: Int): Flow<List<TenantRegistrationJoin>>

    // 2. Muddati o'tganlar (houseId bo'yicha)
    @Query("""
    SELECT t.id AS tenantId, t.fullName, t.photoPath, c.id AS contractId, 
           c.isRegistered, c.regStartDate, c.regEndDate
    FROM tenants t
    INNER JOIN contracts c ON t.id = c.tenantId
    WHERE c.isRegistered = 1 
      AND c.regEndDate < :now
      AND c.houseId = :houseId
    ORDER BY c.regEndDate DESC
""")
    fun getExpiredTenants(now: Long, houseId: Int): Flow<List<TenantRegistrationJoin>>

    // 3. Propiskasizlar (houseId bo'yicha)
    @Query("""
    SELECT t.id AS tenantId, t.fullName, t.photoPath, c.id AS contractId, 
           c.isRegistered, c.regStartDate, c.regEndDate
    FROM tenants t
    INNER JOIN contracts c ON t.id = c.tenantId
    WHERE c.isRegistered = 0
      AND c.houseId = :houseId
""")
    fun getTenantsWithoutRegistration(houseId: Int): Flow<List<TenantRegistrationJoin>>


    @Query(
        """
    SELECT 
        c.id AS contractId,
        c.checkInDate AS checkInDate,
        c.agreedPrice AS agreedPrice,
        COALESCE(SUM(p.amount), 0.0) AS totalPaid
    FROM contracts c
    LEFT JOIN payments p ON p.contractId = c.id
    WHERE c.status = 'ACTIVE'
    GROUP BY c.id
    """
    )
    fun getActiveContractsForDebtCalc(): Flow<List<ActiveContractDebtRow>>

}
