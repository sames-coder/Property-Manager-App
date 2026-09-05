package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.PaymentDomain
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/*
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
*/



interface PaymentRepository {
    // Shartnomaga bog'liq to'lovlarni xonadon bo'yicha olish
    suspend fun getPaymentsByContract(contractId: Int, houseId: Int): List<PaymentDomain>

    // Yangi to'lov qo'shish
    suspend fun addPayment(payment: PaymentDomain)

    // To'lovni xonadon kontekstida xavfsiz o'chirish
    suspend fun deletePayment(id: Int, houseId: Int)

    // Statistika uchun jami daromadni hisoblash (houseId bilan)
    suspend fun getTotalIncome(start: Long, end: Long, houseId: Int): Double

    // Sana oralig'i bo'yicha to'lovlar ro'yxati
    suspend fun getPaymentsByDateRange(start: Long, end: Long, houseId: Int): List<PaymentDomain>

    // Berilgan oy va yil uchun to'langan shartnoma ID larini olish
    suspend fun getPaidContractIds(contractIds: Set<Int>, year: Int, month: Int, houseId: Int): List<Int>

    // Xonadondagi barcha to'lovlar oqimi
    fun getAllPayments(houseId: Int): Flow<List<PaymentDomain>>

    // Oy va yil bo'yicha filtrlangan to'lovlar oqimi
    fun getPaymentsByMonth(year: Int, month: Int, houseId: Int): Flow<List<PaymentDomain>>

    // Aniq bir kunlik to'lovlar oqimi (LocalDate orqali)
    fun getPaymentsByDate(date: LocalDate, houseId: Int): Flow<List<PaymentDomain>>

    suspend fun updatePayment(payment: PaymentDomain)

}