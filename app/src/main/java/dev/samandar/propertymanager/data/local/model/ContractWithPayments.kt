package dev.samandar.propertymanager.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.entity.PaymentEntity
import dev.samandar.propertymanager.data.mapper.toDomain
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus

data class ContractWithPayments(
    @Embedded val contract: ContractEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "contractId"
    )
    val payments: List<PaymentEntity>
) {
    // ContractWithPayments.kt faylida
    fun toDomain(): ContractDomain {
        return ContractDomain(
            id = contract.id,
            roomId = contract.roomId,
            tenantId = contract.tenantId,
            checkInDate = contract.checkInDate,
            endDate = contract.endDate,
            agreedPrice = contract.agreedPrice,
            status = dev.samandar.propertymanager.domain.model.ContractStatus.valueOf(contract.status),
            // Mana bu qator xatolikni yo'qotadi:
            payments = payments.map { paymentEntity ->
                PaymentDomain(
                    id = paymentEntity.id,
                    contractId = paymentEntity.contractId,
                    amount = paymentEntity.amount, // Entity'dagi maydonlar nomi bilan moslang
                    paymentDate = paymentEntity.paymentDate,
                    status = PaymentStatus.valueOf(paymentEntity.status), // Agar status string bo'lsa
                    note = paymentEntity.note,
                    isPaid = paymentEntity.isPaid,
                    year = paymentEntity.year,
                    month = paymentEntity.month
                )
            },
            tariffId = contract.tariffId
        )
    }
}