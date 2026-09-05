package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.RoomDomain
import kotlinx.coroutines.flow.Flow



interface RoomRepository {
    // Tanlangan xonadon (houseId) bo'yicha barcha xonalarni olish
    fun getAllRooms(houseId: Int): Flow<List<RoomDomain>>

    // Xonadagi aktiv shartnomalarni xonadon bo'yicha tekshirish
    suspend fun getContractsByRoomId(roomId: Int, houseId: Int): List<ContractDomain>

    // Bitta xonani xonadon kontekstida olish
    suspend fun getRoomById(id: Int, houseId: Int): RoomDomain?

    suspend fun addRoom(room: RoomDomain)
    suspend fun updateRoom(room: RoomDomain)
    suspend fun deleteRoom(room: RoomDomain)
}