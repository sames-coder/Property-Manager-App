package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.PaymentDao
import dev.samandar.propertymanager.data.mapper.*
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(private val dao: PaymentDao) : PaymentRepository {
    override suspend fun getPaymentsByContract(contractId: Int): List<PaymentDomain> {
        // DAO dan kelgan ro'yxatni .map { it.toDomain() } orqali o'girib qaytaramiz
        return dao.getPaymentsByContractId(contractId).map { it.toDomain() }
    }



    override suspend fun addPayment(payment: PaymentDomain) =
        dao.insertPayment(payment.toEntity())

    override suspend fun deletePayment(id: Int) =
        dao.deletePayment(id)

    override suspend fun getTotalIncome(start: Long, end: Long) =
        dao.getTotalIncome(start, end) ?: 0.0

    override suspend fun getPaymentsByDateRange(start: Long, end: Long) =
        dao.getPaymentsByDateRange(start, end).map { it.toDomain() }

    override suspend fun getPaidContractIds(
        contractIds: Set<Int>,
        year: Int,
        month: Int,
    ): List<Int> {
        if (contractIds.isEmpty()) return emptyList()
        return dao.getPaidContractIds(contractIds, year, month)
    }

    override fun getAllPayments(): Flow<List<PaymentDomain>> {
        return dao.getAllPaymentsFlow().map { list ->
            list.map { it.toDomain() } // Entity -> Domain mapper
        }
    }

    // year/month Int ustunlari orqali — to'g'ri va tez
    override fun getPaymentsByMonth(year: Int, month: Int): Flow<List<PaymentDomain>> =
        dao.getPaymentsByMonthFlow(year, month).map { list -> list.map { it.toDomain() } }

    // Kun boshi va ertasi kun boshi orasidagi barcha to'lovlar
    // ZoneId.systemDefault() — qurilma vaqt zonasida to'g'ri ishlaydi
    override fun getPaymentsByDate(date: LocalDate): Flow<List<PaymentDomain>> {
        val zone = ZoneId.systemDefault()
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return dao.getPaymentsByDateFlow(dayStart, dayEnd).map { list -> list.map { it.toDomain() } }
    }
}