package dev.samandar.propertymanager.data.repository

import androidx.room.withTransaction
import dev.samandar.propertymanager.data.local.AppDatabase
import dev.samandar.propertymanager.data.local.dao.RoomDao
import dev.samandar.propertymanager.data.mapper.toDomain
import dev.samandar.propertymanager.data.mapper.toEntity
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.repository.RoomRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton



@Singleton
class RoomRepositoryImpl @Inject constructor(
    private val roomDao: RoomDao,
    private val database: AppDatabase
) : RoomRepository {

    // Katta ma'lumotlar oqimini flatMapLatest orqali xavfsiz boshqaramiz
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAllRooms(houseId: Int): Flow<List<RoomDomain>> =
        roomDao.getAllRoomsWithTariffs(houseId)
            .flatMapLatest { roomsWithTariffs ->
                if (roomsWithTariffs.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    // Har bir xona tariflaridagi aktiv band qilingan joylarni (occupiedCount) kuzatamiz
                    val roomFlows = roomsWithTariffs.map { roomWithTariff ->
                        roomDao.getTariffsWithCountFlow(roomWithTariff.room.id, houseId)
                            .map { tariffsWithCount ->
                                RoomDomain(
                                    id = roomWithTariff.room.id,
                                    houseId = roomWithTariff.room.houseId,
                                    number = roomWithTariff.room.number,
                                    floor = roomWithTariff.room.floor,
                                    category = roomWithTariff.room.category,
                                    tariffs = tariffsWithCount.map { it.toDomain() }
                                )
                            }
                    }
                    // Barcha oqimlarni yagona ro'yxatga birlashtiramiz
                    combine(roomFlows) { it.toList() }
                }
            }

    override suspend fun getContractsByRoomId(roomId: Int, houseId: Int): List<ContractDomain> =
        roomDao.getContractsByRoomId(roomId, houseId).map { it.toDomain() }

    override suspend fun getRoomById(id: Int, houseId: Int): RoomDomain? {
        val roomWithTariffs = roomDao.getRoomWithTariffsById(id, houseId) ?: return null

        // Tariflar uchun aktiv ijarachilar sonini hisoblab olamiz
        val tariffsWithCount = roomDao.getTariffsWithCount(id, houseId)

        return RoomDomain(
            id = roomWithTariffs.room.id,
            houseId = roomWithTariffs.room.houseId,
            number = roomWithTariffs.room.number,
            floor = roomWithTariffs.room.floor,
            category = roomWithTariffs.room.category,
            tariffs = tariffsWithCount.map { it.toDomain() }
        )
    }
/*
    override suspend fun addRoom(room: RoomDomain) {
        val roomEntity = room.toEntity()
        // Xona qo'shilib, uning yangi auto-generated ID si olinadi
        val roomId = roomDao.insertRoom(roomEntity)

        // Tariflar saqlanayotganda yangi xona ID si va joriy houseId bog'lanadi
        val tariffEntities = room.tariffs.map { it.toEntity(roomId.toInt(), room.houseId) }
        roomDao.insertTariffs(tariffEntities)
    }*/

    override suspend fun addRoom(room: RoomDomain) {
        // ── Yagona xavfsiz tranzaksiya bloki ──────────────────────────
        database.withTransaction {
            // 1. Xonani bazaga joylaymiz va avto-generatsiya bo'lgan ID ni olamiz
            val roomEntity = room.toEntity()
            val roomId = roomDao.insertRoom(roomEntity)

            // 2. Domain modellarni Entity-ga o'giramiz (haqiqiy roomId va houseId ni biriktirib)
            val tariffEntities = room.tariffs.map { tariff ->
                tariff.toEntity(
                    roomId = roomId.toInt(),
                    houseId = room.houseId
                )
            }

            // 3. Tariflar ro'yxatini bazaga yozamiz
            roomDao.insertTariffs(tariffEntities)
        }
        // ─────────────────────────────────────────────────────────────
        // Agar yuqoridagi 3 ta qadamdan birortasida xato chiqsa, Room bazani
        // avtomatik ravishda eski holatiga qaytaradi (Rollback). Chala xona qolib ketmaydi!
    }



    override suspend fun updateRoom(room: RoomDomain) {
        // Asosiy xona ma'lumotlarini yangilash
        roomDao.updateRoom(room.toEntity())

        // Unga tegishli tariflarni ham xona va xonadon ID lari bilan yangilash
        val tariffEntities = room.tariffs.map { it.toEntity(room.id, room.houseId) }
        roomDao.updateTariffs(tariffEntities)
    }

    override suspend fun deleteRoom(room: RoomDomain) {
        roomDao.deleteRoom(room.toEntity())
    }
}