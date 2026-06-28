package dev.samandar.propertymanager.viewmodel.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.RoomWithStatus
import dev.samandar.propertymanager.domain.model.TariffDomain
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class RoomFilter(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1
)



data class CategoryStat(
    val category: RoomCategory,
    val occupied: Int,
    val total: Int
)



@HiltViewModel
class RoomListViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    private val contractRepository: ContractRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(RoomFilter())

    val rooms: StateFlow<List<RoomWithStatus>> = combine(
        roomRepository.getAllRooms(),
        _filter
    ) { roomList, filter ->
        val (monthStart, monthEnd) = getMonthRange(filter.year, filter.month)


        // suspend funksiyalarni flatMapLatest + flow orqali chaqiramiz
        Pair(roomList, Pair(monthStart, monthEnd))
    }
        .flatMapLatest { (roomList, range) ->
            val (monthStart, monthEnd) = range
            flow {
                val result = roomList.map { room ->

                    // 1. Umumiy active count
                    val totalCount = contractRepository.getContractCountForRoomInRange(
                        roomId = room.id,
                        monthStart = monthStart,
                        monthEnd = monthEnd
                    )

                    // 2. Har tarif uchun alohida count — suspend bu yerda ishlaydi
                    val byTariff: Map<Int, Int> = room.tariffs.associate { tariff ->
                        tariff.id to contractRepository.getContractCountForTariffInRange(
                            tariffId = tariff.id,
                            monthStart = monthStart,
                            monthEnd = monthEnd
                        )
                    }

                    RoomWithStatus(
                        room = room,
                        activeTenantCount = totalCount,
                        activeTenantsByTariff = byTariff
                    )
                }
                emit(result)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )


    val categoryStats: StateFlow<List<CategoryStat>> = rooms
        .map { roomList ->
            RoomCategory.entries.map { cat ->
                val roomsOfCat = roomList.filter { it.room.category == cat }
                CategoryStat(
                    category = cat,
                    occupied = roomsOfCat.sumOf { it.room.totalCapacity - it.activeTenantCount },
                    total = roomsOfCat.sumOf { it.room.totalCapacity }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())



    fun updateFilter(year: Int, month: Int) {
        _filter.update { RoomFilter(year, month) }
    }

    fun addRoom(
        number: String,
        category: RoomCategory,
        floor: Int,
        tariffs: List<TariffDomain>
    ) {
        viewModelScope.launch {
            val newRoom = RoomDomain(
                number = number,
                category = category,
                floor = floor,
                tariffs = tariffs
            )
            roomRepository.addRoom(newRoom)
        }
    }

    fun deleteRoom(room: RoomDomain) {
        viewModelScope.launch { roomRepository.deleteRoom(room) }
    }

    private fun getMonthRange(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return start to cal.timeInMillis
    }
}