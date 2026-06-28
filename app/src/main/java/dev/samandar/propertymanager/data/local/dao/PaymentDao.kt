package dev.samandar.propertymanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.entity.PaymentEntity
import dev.samandar.propertymanager.data.local.model.PaymentWithDetails
import dev.samandar.propertymanager.domain.model.ContractStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE contractId = :contractId ORDER BY paymentDate DESC")
    fun getPaymentsByContract(contractId: Int): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE contractId = :contractId ORDER BY paymentDate DESC")
    suspend fun getPaymentsByContractId(contractId: Int): List<PaymentEntity>

    @Query("""
    SELECT DISTINCT contractId 
    FROM payments
    WHERE contractId IN (:contractIds)
      AND year = :year
      AND month = :month
      AND isPaid = 1
""")
    suspend fun getPaidContractIds(
        contractIds: Set<Int>,
        year: Int,
        month: Int
    ): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    // QO'SHILDI: O'chirish funksiyasi
    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deletePayment(id: Int)

    @Query("SELECT SUM(amount) FROM payments WHERE paymentDate BETWEEN :start AND :end")
    suspend fun getTotalIncome(start: Long, end: Long): Double?

    // QO'SHILDI: Sana oralig'i bo'yicha qidiruv
    @Query("SELECT * FROM payments WHERE paymentDate BETWEEN :start AND :end ORDER BY paymentDate DESC")
    suspend fun getPaymentsByDateRange(start: Long, end: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE year = :year AND month = :month")
    suspend fun getPaymentsByMonthYear(year: Int, month: Int): List<PaymentEntity>



    @Query("""
    SELECT p.*, t.fullName as tenantName, r.number as roomNumber, t.photoPath as tenantPhoto
    FROM payments p
    INNER JOIN contracts c ON p.contractId = c.id
    INNER JOIN tenants t ON c.tenantId = t.id
    INNER JOIN rooms r ON c.roomId = r.id
    WHERE p.year = :year AND p.month = :month
""")
    suspend fun getPaymentsWithDetails(year: Int, month: Int): List<PaymentWithDetails>


    @Query("SELECT * FROM payments")
    fun getAllPaymentsFlow(): Flow<List<PaymentEntity>>


    @Query("""
        SELECT * FROM payments 
        WHERE strftime('%Y', paymentDate / 1000, 'unixepoch') = :year 
        AND strftime('%m', paymentDate / 1000, 'unixepoch') = :month
    """)
    fun getPaymentsByMonthFlow(year: String, month: String): Flow<List<PaymentEntity>>

    // 3. Aniq sana bo'yicha to'lovlar
    @Query("SELECT * FROM payments WHERE paymentDate = :timestamp")
    fun getPaymentsByDateFlow(timestamp: Long): Flow<List<PaymentEntity>>


    // Oy bo'yicha: payments jadvalida year/month ustunlari bor — ularni ishlatamiz
    // strftime ishlatmaslik — year/month Int ustunlari aniqroq va tezroq
    @Query("SELECT * FROM payments WHERE year = :year AND month = :month")
    fun getPaymentsByMonthFlow(year: Int, month: Int): Flow<List<PaymentEntity>>

    // Kun bo'yicha: paymentDate BETWEEN kun boshi va kun oxiri
    // Exact timestamp o'rniga range ishlatamiz — bu har doim to'g'ri ishlaydi
    @Query("""
        SELECT * FROM payments 
        WHERE paymentDate >= :dayStart 
          AND paymentDate < :dayEnd
    """)
    fun getPaymentsByDateFlow(dayStart: Long, dayEnd: Long): Flow<List<PaymentEntity>>
}