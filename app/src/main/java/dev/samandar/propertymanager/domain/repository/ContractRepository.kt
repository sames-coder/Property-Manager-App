package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.data.local.model.ContractWithPayments
import dev.samandar.propertymanager.domain.model.*
import kotlinx.coroutines.flow.Flow

interface ContractRepository {
    fun getActiveContracts(): Flow<List<ContractWithDetails>>
    fun getAllContracts(): Flow<List<ContractWithDetails>>
    suspend fun getContractById(id: Int): ContractDomain?
    suspend fun getContractsByTenantId(tenantId: Int): List<ContractDomain>
    suspend fun getActiveContractCountForRoom(roomId: Int): Int

    suspend fun getRoomNumberByContractId(contractId: Int): String?

    fun getContractsActiveInRange(monthStart: Long, monthEnd: Long): Flow<List<ContractWithDetails>>





    suspend fun getContractCountForRoomInRange(
        roomId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int


    fun getContractsWithPayments(): Flow<List<ContractDomain>>
    suspend fun addContract(contract: ContractDomain): Long
    suspend fun updateContractStatus(
        contractId: Int,
        newStatus: ContractStatus,
        endDate: Long? = null
    )
    suspend fun deleteContract(id: Int)




    suspend fun updateContract(contract: ContractDomain)

    suspend fun deleteRoomId(roomId: Int)


    suspend fun getContractCountForTariffInRange(
        tariffId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int


}