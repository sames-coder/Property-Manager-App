package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.PaymentDao
import dev.samandar.propertymanager.data.mapper.toDomain
import dev.samandar.propertymanager.data.mapper.toEntity
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/*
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
        return dao.getPaymentsByDateFlow(dayStart, dayEnd)
            .map { list -> list.map { it.toDomain() } }
    }
}
*/



@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val dao: PaymentDao,
) : PaymentRepository {

    override suspend fun getPaymentsByContract(contractId: Int, houseId: Int): List<PaymentDomain> {
        return dao.getPaymentsByContractId(contractId, houseId).map { it.toDomain() }
    }

    override suspend fun addPayment(payment: PaymentDomain) {
        dao.insertPayment(payment.toEntity())
    }

    override suspend fun deletePayment(id: Int, houseId: Int) {
        // Avval yozgan PaymentDao dagi xavfsiz o'chirish metodini chaqiramiz
        dao.deletePaymentById(id, houseId)
    }

    override suspend fun getTotalIncome(start: Long, end: Long, houseId: Int): Double {
        return dao.getTotalIncome(start, end, houseId) ?: 0.0
    }

    override suspend fun getPaymentsByDateRange(
        start: Long,
        end: Long,
        houseId: Int,
    ): List<PaymentDomain> {
        return dao.getPaymentsByDateRange(start, end, houseId).map { it.toDomain() }
    }

    override suspend fun getPaidContractIds(
        contractIds: Set<Int>,
        year: Int,
        month: Int,
        houseId: Int,
    ): List<Int> {
        if (contractIds.isEmpty()) return emptyList()
        return dao.getPaidContractIds(contractIds, year, month, houseId)
    }

    override fun getAllPayments(houseId: Int): Flow<List<PaymentDomain>> {
        return dao.getAllPaymentsFlow(houseId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getPaymentsByMonth(
        year: Int,
        month: Int,
        houseId: Int,
    ): Flow<List<PaymentDomain>> {
        return dao.getPaymentsByMonthFlow(year, month, houseId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getPaymentsByDate(date: LocalDate, houseId: Int): Flow<List<PaymentDomain>> {
        val zone = ZoneId.systemDefault()
        // Kun boshi va keyingi kun boshini topib, timestamp range hosil qilamiz
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        return dao.getPaymentsByDateFlow(dayStart, dayEnd, houseId).map { list ->
            list.map { it.toDomain() }
        }
    }


    override suspend fun updatePayment(payment: PaymentDomain) {
        dao.updatePayment(payment.toEntity())
    }




}