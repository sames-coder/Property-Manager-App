package dev.samandar.propertymanager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.entity.PaymentEntity
import dev.samandar.propertymanager.data.local.model.PaymentWithDetails
import dev.samandar.propertymanager.domain.model.ContractStatus
import kotlinx.coroutines.flow.Flow


@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE contractId = :contractId AND houseId = :houseId ORDER BY paymentDate DESC")
    fun getPaymentsByContract(contractId: Int, houseId: Int): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE contractId = :contractId AND houseId = :houseId ORDER BY paymentDate DESC")
    suspend fun getPaymentsByContractId(contractId: Int, houseId: Int): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE houseId = :houseId ORDER BY paymentDate DESC")
    fun getAllPaymentsFlow(houseId: Int): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE year = :year AND month = :month AND houseId = :houseId ORDER BY paymentDate DESC")
    fun getPaymentsByMonthFlow(year: Int, month: Int, houseId: Int): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE year = :year AND month = :month AND houseId = :houseId ORDER BY paymentDate DESC")
    suspend fun getPaymentsByMonthYear(year: Int, month: Int, houseId: Int): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE paymentDate >= :dayStart AND paymentDate < :dayEnd AND houseId = :houseId ORDER BY paymentDate DESC")
    fun getPaymentsByDateFlow(dayStart: Long, dayEnd: Long, houseId: Int): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE paymentDate BETWEEN :start AND :end AND houseId = :houseId ORDER BY paymentDate DESC")
    suspend fun getPaymentsByDateRange(start: Long, end: Long, houseId: Int): List<PaymentEntity>

    @Query("""
        SELECT DISTINCT contractId 
        FROM payments
        WHERE contractId IN (:contractIds)
          AND year = :year
          AND month = :month
          AND isPaid = 1
          AND houseId = :houseId
    """)
    suspend fun getPaidContractIds(contractIds: Set<Int>, year: Int, month: Int, houseId: Int): List<Int>

    @Query("SELECT SUM(amount) FROM payments WHERE paymentDate BETWEEN :start AND :end AND houseId = :houseId")
    suspend fun getTotalIncome(start: Long, end: Long, houseId: Int): Double?

    @Query("""
        SELECT p.*, t.fullName as tenantName, r.number as roomNumber, t.photoPath as tenantPhoto
        FROM payments p
        INNER JOIN contracts c ON p.contractId = c.id
        INNER JOIN tenants t ON c.tenantId = t.id
        INNER JOIN rooms r ON c.roomId = r.id
        WHERE p.year = :year AND p.month = :month AND p.houseId = :houseId
        ORDER BY p.paymentDate DESC
    """)
    suspend fun getPaymentsWithDetails(year: Int, month: Int, houseId: Int): List<PaymentWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE id = :id AND houseId = :houseId")
    suspend fun deletePaymentById(id: Int, houseId: Int)
    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE year = :year AND month = :month")
    fun getMonthlyRevenue(year: Int, month: Int): Flow<Double>

}