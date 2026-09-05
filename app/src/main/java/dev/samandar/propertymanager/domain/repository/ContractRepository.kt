package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import dev.samandar.propertymanager.domain.model.TenantWithRegistration
import kotlinx.coroutines.flow.Flow


interface ContractRepository {
    // 1. Faqat aktiv kontraktlar (Xonadon bo'yicha)
    fun getActiveContracts(houseId: Int): Flow<List<ContractWithDetails>>

    // 2. Barcha kontraktlar (Xonadon bo'yicha)
    fun getAllContracts(houseId: Int): Flow<List<ContractWithDetails>>

    // 3. ID bo'yicha olish
    suspend fun getContractById(id: Int, houseId: Int): ContractDomain?

    // ijarachi ID si bo'yicha shartnomalarni olish
    suspend fun getContractsByTenantId(tenantId: Int, houseId: Int): List<ContractDomain>

    // Xonadagi aktiv shartnomalar sonini olish
    suspend fun getActiveContractCountForRoom(roomId: Int, houseId: Int): Int

    // Shartnoma ID si orqali xona raqamini bilish
    suspend fun getRoomNumberByContractId(contractId: Int, houseId: Int): String?

    // Ma'lum sana oralig'ida aktiv bo'lgan shartnomalar
    fun getContractsActiveInRange(
        monthStart: Long,
        monthEnd: Long,
        houseId: Int,
    ): Flow<List<ContractWithDetails>>

    // Xona uchun ma'lum sana oralig'idagi shartnomalar soni
    suspend fun getContractCountForRoomInRange(
        roomId: Int,
        monthStart: Long,
        monthEnd: Long,
        houseId: Int,
    ): Int

    // To'lovlari bilan birga shartnomalar oqimi
    fun getContractsWithPayments(houseId: Int): Flow<List<ContractDomain>>

    // Yangi shartnoma qo'shish
    suspend fun addContract(contract: ContractDomain): Long

    // Shartnoma statusini yangilash (Xonadon xavfsizligi bilan)
    suspend fun updateContractStatus(
        contractId: Int,
        newStatus: ContractStatus,
        endDate: Long? = null,
        houseId: Int,
    )

    // Shartnomani o'chirish
    suspend fun deleteContract(id: Int, houseId: Int)

    // Shartnoma ma'lumotlarini to'liq yangilash
    suspend fun updateContract(contract: ContractDomain)

    // Xonani o'chirish (ContractDao ichidagi metod uchun)
    suspend fun deleteRoomId(roomId: Int, houseId: Int)

    // Tarif bo'yicha ma'lum sana oralig'idagi shartnomalar soni
    suspend fun getContractCountForTariffInRange(
        tariffId: Int,
        monthStart: Long,
        monthEnd: Long,
        houseId: Int,
    ): Int





    // Propiska bo'yicha filterlar
    fun getUnregisteredContracts(): Flow<List<ContractDomain>>
    fun getActiveRegistrationContracts(now: Long): Flow<List<ContractDomain>>
    fun getExpiredRegistrationContracts(now: Long): Flow<List<ContractDomain>>


    fun getUnregisteredTenants(houseId: Int): Flow<List<TenantWithRegistration>>

    fun getActiveTenants(now: Long, houseId: Int): Flow<List<TenantWithRegistration>>

    fun getExpiredTenants(now: Long, houseId: Int): Flow<List<TenantWithRegistration>>


    // Propiska amallari
    suspend fun updateRegistration(contractId: Int, startDate: Long, endDate: Long)
    suspend fun clearRegistration(contractId: Int)
}
