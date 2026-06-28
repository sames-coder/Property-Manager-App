package dev.samandar.propertymanager.data.repository

import android.util.Log
import dev.samandar.propertymanager.data.local.dao.RoomDao
import dev.samandar.propertymanager.data.mapper.*
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.repository.RoomRepository
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import dev.samandar.propertymanager.domain.model.ContractDomain



class RoomRepositoryImpl @Inject constructor(
    private val roomDao: RoomDao
) : RoomRepository {


    override fun getAllRooms(): Flow<List<RoomDomain>> =
        roomDao.getAllRoomsWithTariffs()
            .flatMapLatest { roomsWithTariffs ->
                if (roomsWithTariffs.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    // Har xona uchun Flow — barchasi birgalikda kuzatiladi
                    val roomFlows = roomsWithTariffs.map { roomWithTariff ->
                        roomDao.getTariffsWithCountFlow(roomWithTariff.room.id)
                            .map { tariffsWithCount ->
                                roomWithTariff.toDomain(tariffsWithCount)
                            }
                    }
                    // Barchasi o'zgarganda qayta hisoblaydi
                    combine(roomFlows) { it.toList() }
                }
            }

    override suspend fun getContractsByRoomId(roomId: Int): List<ContractDomain> =
        roomDao.getContractsByRoomId(roomId).map { it.toDomain() }


    override suspend fun getRoomById(id: Int): RoomDomain? {
        val roomWithTariffs = roomDao.getRoomWithTariffsById(id) ?: return null

        // Tariflar uchun ijarachilarni hisoblab olamiz
        val tariffsWithCount = roomDao.getTariffsWithCountByRoom(id)

        // Mapperga uzatamiz
        return roomWithTariffs.toDomain(tariffsWithCount)
    }


    // 3. Xonani va uning tariflarini tranzaksiya ichida qo'shish
    // Bu yerda biz insertRoom va insertTariffs ni birgalikda bajaramiz
    override suspend fun addRoom(room: RoomDomain) {
        val roomEntity = room.toEntity()
        val roomId = roomDao.insertRoom(roomEntity)

        // Agar xona qo'shilgach, unga tegishli tariflarni ham saqlaymiz
        val tariffEntities = room.tariffs.map { it.toEntity(roomId.toInt()) }
        roomDao.insertTariffs(tariffEntities)
    }

    override suspend fun updateRoom(room: RoomDomain) {
        // Asosiy ma'lumotni yangilash
        roomDao.updateRoom(room.toEntity())

        // Tariflarni yangilash
        val tariffEntities = room.tariffs.map { it.toEntity(room.id) }
        roomDao.updateTariffs(tariffEntities)
    }

    override suspend fun deleteRoom(room: RoomDomain) {
        roomDao.deleteRoom(room.toEntity())
    }
}