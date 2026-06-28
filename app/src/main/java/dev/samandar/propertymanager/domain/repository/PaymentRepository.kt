package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.PaymentDomain
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PaymentRepository {
    suspend fun getPaymentsByContract(contractId: Int): List<PaymentDomain>
    suspend fun addPayment(payment: PaymentDomain)
    suspend fun deletePayment(id: Int)
    // Hisobotlar uchun optimal qidiruvlar
    suspend fun getTotalIncome(start: Long, end: Long): Double
    suspend fun getPaymentsByDateRange(start: Long, end: Long): List<PaymentDomain>

    suspend fun getPaidContractIds(contractIds: Set<Int>, year: Int, month: Int): List<Int>

    fun getAllPayments(): Flow<List<PaymentDomain>>

    fun getPaymentsByMonth(year: Int, month: Int): Flow<List<PaymentDomain>>
    fun getPaymentsByDate(date: LocalDate): Flow<List<PaymentDomain>>



}