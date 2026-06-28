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

/*
@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms")
    fun getAllRooms(): Flow<List<RoomEntity>>


    @Query("SELECT * FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE'")
    suspend fun getContractsByRoomId(roomId: Int): List<ContractEntity>


    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getRoomById(id: Int): RoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: RoomEntity)

    @Update
    suspend fun updateRoom(room: RoomEntity)

    @Delete
    suspend fun deleteRoom(room: RoomEntity)
}*/



@Dao
interface RoomDao {

    // ── O'qish (Queries) ──────────────────────────────────────────

    @Transaction
    @Query("SELECT * FROM rooms")
    fun getAllRoomsWithTariffs(): Flow<List<RoomWithTariffs>>

    @Transaction
    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getRoomWithTariffsById(id: Int): RoomWithTariffs?

    // ── Yozish (Inserts/Updates) ──────────────────────────────────


    @Query("SELECT * FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE'")
    suspend fun getContractsByRoomId(roomId: Int): List<ContractEntity>


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: RoomEntity): Long // ID ni qaytaradi

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTariffs(tariffs: List<RoomTariffEntity>)

    @Update
    suspend fun updateRoom(room: RoomEntity)

    @Delete
    suspend fun deleteRoom(room: RoomEntity)

    // Tariflarni alohida yangilash uchun (Status o'zgarganda)
    @Update
    suspend fun updateTariffs(tariffs: List<RoomTariffEntity>)



    @Query("SELECT * FROM rooms")
    suspend fun getAllRooms(): List<RoomEntity>

    @Query("""
    SELECT t.id, t.roomId, t.price, t.capacity, t.isParted,
           COUNT(c.id) as occupiedCount
    FROM room_tariffs t
    LEFT JOIN contracts c 
        ON c.tariffId = t.id 
        AND c.status = 'ACTIVE'
    WHERE t.roomId = :roomId
    GROUP BY t.id
""")
    suspend fun getTariffsWithCount(roomId: Int): List<TariffWithCount>

    // RoomDao.kt — yangi method qo'shing
    @Query("""
    SELECT t.id, t.roomId, t.price, t.capacity, t.isParted,
           COUNT(c.id) as occupiedCount
    FROM room_tariffs t
    LEFT JOIN contracts c 
        ON c.tariffId = t.id 
        AND c.status = 'ACTIVE'
    WHERE t.roomId = :roomId
    GROUP BY t.id
""")
    fun getTariffsWithCountFlow(roomId: Int): Flow<List<TariffWithCount>>  // ← suspend yo'q, Flow


    // RoomDao
    @Transaction
    @Query("""
    SELECT t.id, t.roomId, t.price, t.capacity, t.isParted,
           (SELECT COUNT(c.id) FROM contracts c 
            WHERE c.tariffId = t.id AND c.status = 'ACTIVE') as occupiedCount
    FROM room_tariffs t
    WHERE t.roomId = :roomId
""")
    suspend fun getTariffsWithCountByRoom(roomId: Int): List<TariffWithCount>

}
