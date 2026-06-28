package dev.samandar.propertymanager.domain.repository

import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.RoomDomain
import kotlinx.coroutines.flow.Flow

interface RoomRepository {
    fun getAllRooms(): Flow<List<RoomDomain>>

    suspend fun getContractsByRoomId(roomId: Int): List<ContractDomain>


    suspend fun getRoomById(id: Int): RoomDomain?
    suspend fun addRoom(room: RoomDomain)
    suspend fun updateRoom(room: RoomDomain)
    suspend fun deleteRoom(room: RoomDomain)
}