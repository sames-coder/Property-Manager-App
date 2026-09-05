package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.ActiveContractDebtRow
import dev.samandar.propertymanager.data.local.dao.ContractDao
import dev.samandar.propertymanager.data.local.dao.HouseDao
import dev.samandar.propertymanager.data.local.dao.PaymentDao
import dev.samandar.propertymanager.data.local.dao.RoomDao
import dev.samandar.propertymanager.data.mapper.toDomain
import dev.samandar.propertymanager.data.mapper.toEntity
import dev.samandar.propertymanager.domain.model.House
import dev.samandar.propertymanager.domain.repository.HouseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import dev.samandar.propertymanager.ui.screens.houseDashboard.HouseStats
import dev.samandar.propertymanager.ui.screens.houseDashboard.DashboardOverview
import kotlinx.coroutines.flow.combine
import java.util.Calendar

@Singleton
class HouseRepositoryImpl @Inject constructor(
    private val houseDao: HouseDao,
    private val roomDao: RoomDao,
    private val paymentDao: PaymentDao,
    private val contractDao: ContractDao,
) : HouseRepository {

    // Flow ichidagi Entity ro'yxatini Domain ro'yxatiga o'giramiz
    override fun getAllHouses(): Flow<List<House>> {
        return houseDao.getAllHouses().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    // Entity -> Domain mapping
    override suspend fun getHouseById(houseId: Int): House? {
        return houseDao.getHouseById(houseId)?.toDomain()
    }

    // Domain -> Entity mapping va bazaga yozish
    override suspend fun insertHouse(house: House): Long {
        return houseDao.insertHouse(house.toEntity())
    }

    override suspend fun updateHouse(house: House) {
        houseDao.updateHouse(house.toEntity())
    }

    override suspend fun deleteHouse(house: House) {
        houseDao.deleteHouse(house.toEntity())
    }




    override fun getHousesWithStats(): Flow<List<HouseStats>> =
        houseDao.getHousesWithStats().map { rows ->
            rows.map { row ->
                HouseStats(
                    house = House(id = row.houseId, name = row.name, address = row.address),
                    roomCount = row.roomCount,
                    totalCapacity = row.totalCapacity,
                    occupiedCapacity = row.occupiedCapacity,
                    tenantCount = row.tenantCount,
                )
            }
        }

    override fun getDashboardOverview(): Flow<DashboardOverview> {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1

        return combine(
            paymentDao.getMonthlyRevenue(year, month),
            roomDao.getRoomOccupancyOverview(),
            contractDao.getActiveContractsForDebtCalc(),
        ) { revenue, occupancy, debtRows ->
            DashboardOverview(
                monthlyRevenue = revenue,
                totalDebt = calculateTotalDebt(debtRows),
                totalRooms = occupancy.totalRooms,
                occupiedRooms = occupancy.occupiedRooms,
            )
        }
    }

    /**
     * Yaqinlashgan qarzdorlik: har bir aktiv shartnoma uchun check-in
     * sanasidan hozirgacha o'tgan oylar soni × kelishilgan narx, minus
     * to'langan summa. Jarima hisobga OLINMAYDI (fine hisob-kitobi og'ir,
     * TenantDetails darajasida ContractMonthFinanceResolver orqali aniq
     * ko'rsatiladi).
     */
    private fun calculateTotalDebt(rows: List<ActiveContractDebtRow>): Double {
        val nowMillis = System.currentTimeMillis()
        return rows.sumOf { row ->
            val monthsElapsed = monthsBetween(row.checkInDate, nowMillis) + 1
            val expected = row.agreedPrice * monthsElapsed
            (expected - row.totalPaid).coerceAtLeast(0.0)
        }
    }

    private fun monthsBetween(startMillis: Long, endMillis: Long): Int {
        val start = Calendar.getInstance().apply { timeInMillis = startMillis }
        val end = Calendar.getInstance().apply { timeInMillis = endMillis }
        val diff = (end.get(Calendar.YEAR) - start.get(Calendar.YEAR)) * 12 +
                (end.get(Calendar.MONTH) - start.get(Calendar.MONTH))
        return diff.coerceAtLeast(0)
    }
}