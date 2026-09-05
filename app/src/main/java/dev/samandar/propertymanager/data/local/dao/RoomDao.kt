package dev.samandar.propertymanager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import dev.samandar.propertymanager.data.local.entity.ContractEntity
import dev.samandar.propertymanager.data.local.entity.RoomEntity
import dev.samandar.propertymanager.data.local.entity.RoomTariffEntity
import dev.samandar.propertymanager.data.local.model.RoomWithTariffs
import dev.samandar.propertymanager.data.local.model.TariffWithCount
import kotlinx.coroutines.flow.Flow


data class RoomOccupancyRow(
    val totalRooms: Int,
    val occupiedRooms: Int,
)

@Dao
interface RoomDao {
    @Transaction
    @Query("SELECT * FROM rooms WHERE houseId = :houseId ORDER BY id DESC")
    fun getAllRoomsWithTariffs(houseId: Int): Flow<List<RoomWithTariffs>>

    @Query("SELECT * FROM rooms WHERE houseId = :houseId")
    suspend fun getAllRooms(houseId: Int): List<RoomEntity>

    @Transaction
    @Query("SELECT * FROM rooms WHERE id = :id AND houseId = :houseId LIMIT 1")
    suspend fun getRoomWithTariffsById(id: Int, houseId: Int): RoomWithTariffs?

    @Query("SELECT * FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE' AND houseId = :houseId")
    suspend fun getContractsByRoomId(roomId: Int, houseId: Int): List<ContractEntity>

    @Query("""
        SELECT t.id, t.roomId, t.price, t.capacity, t.isParted,
               (SELECT COUNT(c.id) FROM contracts c 
                WHERE c.tariffId = t.id AND c.status = 'ACTIVE' AND c.houseId = :houseId) as occupiedCount
        FROM room_tariffs t
        WHERE t.roomId = :roomId
    """)
    fun getTariffsWithCountFlow(roomId: Int, houseId: Int): Flow<List<TariffWithCount>>

    @Query("""
        SELECT t.id, t.roomId, t.price, t.capacity, t.isParted,
               (SELECT COUNT(c.id) FROM contracts c 
                WHERE c.tariffId = t.id AND c.status = 'ACTIVE' AND c.houseId = :houseId) as occupiedCount
        FROM room_tariffs t
        WHERE t.roomId = :roomId
    """)
    suspend fun getTariffsWithCount(roomId: Int, houseId: Int): List<TariffWithCount>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: RoomEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTariffs(tariffs: List<RoomTariffEntity>)

    @Transaction
    suspend fun insertRoomWithTariffs(room: RoomEntity, tariffs: List<RoomTariffEntity>) {
        val generatedRoomId = insertRoom(room).toInt()

        val updatedTariffs = tariffs.map { tariff ->
            tariff.copy(roomId = generatedRoomId)
        }

        insertTariffs(updatedTariffs)
    }

    @Update
    suspend fun updateRoom(room: RoomEntity)

    @Update
    suspend fun updateTariffs(tariffs: List<RoomTariffEntity>)

    @Delete
    suspend fun deleteRoom(room: RoomEntity)






    /**
     * Barcha uylar bo'yicha: jami xonalar va kamida bitta aktiv shartnomasi
     * bor xonalar soni ("band xona" — DISTINCT r.id, bir nechta ijarachi
     * bir xonada bo'lsa ham xona bitta marta sanaladi).
     */
    @Query(
        """
    SELECT
        COUNT(DISTINCT r.id) AS totalRooms,
        COUNT(DISTINCT CASE WHEN c.status = 'ACTIVE' THEN r.id END) AS occupiedRooms
    FROM rooms r
    LEFT JOIN contracts c ON c.roomId = r.id
    """
    )
    fun getRoomOccupancyOverview(): Flow<RoomOccupancyRow>
}
