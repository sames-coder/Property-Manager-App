package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.ContractDao
import dev.samandar.propertymanager.data.local.dao.PaymentDao
import dev.samandar.propertymanager.data.local.model.ContractWithPayments
import dev.samandar.propertymanager.data.mapper.*
import dev.samandar.propertymanager.domain.model.*
import dev.samandar.propertymanager.domain.repository.ContractRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ContractRepositoryImpl @Inject constructor(private val dao: ContractDao,private val paymentDao: PaymentDao) : ContractRepository {
    override fun getActiveContracts(): Flow<List<ContractWithDetails>> {
        return dao.getActiveContracts().map { list ->
            list.map { joinResult ->
                ContractWithDetails(
                    contract = joinResult.contract.toDomain(),
                    roomNumber = joinResult.roomNumber,
                    tenantName = joinResult.tenantName,
                    photoPath = joinResult.tenantPhotoPath,
                )
            }
        }
    }
    override fun getAllContracts(): Flow<List<ContractWithDetails>> {
        return dao.getAllContracts().map { list ->
            list.map { joinResult ->
                ContractWithDetails(
                    contract = joinResult.contract.toDomain(), // Entity -> Domain
                    roomNumber = joinResult.roomNumber,
                    tenantName = joinResult.tenantName,
                    photoPath = joinResult.tenantPhotoPath,

                )
            }
        }
    }

    override suspend fun getActiveContractCountForRoom(roomId: Int): Int {
        return dao.getActiveContractCountForRoom(roomId)
    }

    override fun getContractsWithPayments(): Flow<List<ContractDomain>> {
        return dao.getContractsWithPayments().map { list ->
            // list - bu Room dan kelgan ContractWithPayments ro'yxati
            list.map { contractWithPayments ->
                // Har bir ContractWithPayments ni toDomain() orqali o'giramiz
                contractWithPayments.toDomain()
            }
        }
    }

    override fun getContractsActiveInRange(
        monthStart: Long,
        monthEnd: Long
    ): Flow<List<ContractWithDetails>> {
        return dao.getContractsActiveInRange(monthStart, monthEnd).map { list ->
            list.map { joinResult ->
                ContractWithDetails(
                    contract = joinResult.contract.toDomain(),
                    roomNumber = joinResult.roomNumber,
                    tenantName = joinResult.tenantName,
                    photoPath = joinResult.tenantPhotoPath
                )
            }
        }
    }

    override suspend fun getContractCountForRoomInRange(
        roomId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int = dao.getContractCountForRoomInRange(roomId, monthStart, monthEnd)


    override suspend fun getRoomNumberByContractId(contractId: Int): String? =
        dao.getRoomNumberByContractId(contractId)


    override suspend fun getContractById(id: Int) = dao.getContractById(id)?.toDomain()
    override suspend fun addContract(contract: ContractDomain) = dao.insertContract(contract.toEntity())
    override suspend fun updateContractStatus(
        contractId: Int,
        newStatus: ContractStatus,
        endDate: Long?
    ) {
        if (endDate != null) {
            dao.updateStatusAndEndDate(contractId, newStatus.name, endDate)
        } else {
            dao.updateStatus(contractId, newStatus.name)
        }
    }
    override suspend fun deleteContract(id: Int) = dao.deleteContractById(id)


    override suspend fun getContractsByTenantId(tenantId: Int): List<ContractDomain> {
        return dao.getContractsByTenantId(tenantId).map { it.toDomain() }
    }


    override suspend fun updateContract(contract: ContractDomain) {
        // contract.toEntity() orqali Domain modelini DAO tushunadigan Entity ga o'giramiz
        dao.updateContract(contract.toEntity())
    }

    override suspend fun deleteRoomId(roomId: Int) {
        // roomDao ichida ID bo'yicha o'chiradigan funksiya bo'lishi kerak
        dao.deleteRoomById(roomId)
    }


    override suspend fun getContractCountForTariffInRange(
        tariffId: Int,
        monthStart: Long,
        monthEnd: Long
    ): Int = dao.getContractCountForTariffInRange(tariffId, monthStart, monthEnd)


}