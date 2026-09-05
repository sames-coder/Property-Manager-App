package dev.samandar.propertymanager.data.local.dao

import androidx.room.*
import dev.samandar.propertymanager.data.local.entity.HouseEntity
import kotlinx.coroutines.flow.Flow


data class HouseStatsRow(
    val houseId: Int,
    val name: String,
    val address: String,
    val roomCount: Int,
    val totalCapacity: Int,
    val occupiedCapacity: Int,
    val tenantCount: Int,
)


@Dao
interface HouseDao {

    @Query("SELECT * FROM houses ORDER BY id DESC")
    fun getAllHouses(): Flow<List<HouseEntity>>

    @Query("SELECT * FROM houses WHERE id = :houseId LIMIT 1")
    suspend fun getHouseById(houseId: Int): HouseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHouse(house: HouseEntity): Long

    @Update
    suspend fun updateHouse(house: HouseEntity)
    @Delete
    suspend fun deleteHouse(house: HouseEntity)


    @Query(
        """
        SELECT 
            h.id AS houseId,
            h.name AS name,
            h.address AS address,
            COUNT(DISTINCT r.id) AS roomCount,
            COALESCE(SUM(t.capacity), 0) AS totalCapacity,
            COALESCE(SUM(t.occupiedCount), 0) AS occupiedCapacity,
            COUNT(DISTINCT CASE WHEN c.status = 'ACTIVE' THEN c.tenantId END) AS tenantCount
        FROM houses h
        LEFT JOIN rooms r ON r.houseId = h.id
        LEFT JOIN room_tariffs t ON t.roomId = r.id
        LEFT JOIN contracts c ON c.roomId = r.id AND c.status = 'ACTIVE'
        GROUP BY h.id
        ORDER BY h.id DESC
        """
    )
    fun getHousesWithStats(): Flow<List<HouseStatsRow>>
}