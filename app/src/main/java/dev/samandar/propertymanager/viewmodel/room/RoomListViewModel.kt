package dev.samandar.propertymanager.viewmodel.room

import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class RoomFilter(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
)


data class CategoryStat(
    val category: RoomCategory,
    val occupied: Int,
    val total: Int,
)


/*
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
}*/



@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RoomListViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    private val contractRepository: ContractRepository,
    savedStateHandle: SavedStateHandle, // Navigatsiyadan kelgan houseId ni ushlash uchun
) : ViewModel() {

    // Navigatsiyadan kelgan houseId ni olamiz, agar bo'lmasa 0 (yoki fallback)
    private val _houseId = MutableStateFlow(savedStateHandle.get<Int>("houseId") ?: 0)
    val houseId: StateFlow<Int> = _houseId.asStateFlow()

    private val _filter = MutableStateFlow(RoomFilter())
    val filter: StateFlow<RoomFilter> = _filter.asStateFlow()

    // Xonalar oqimi: houseId yoki filter o'zgarganda avtomatik qayta hisoblanadi
    val rooms: StateFlow<List<RoomWithStatus>> = combine(_houseId, _filter) { houseId, filter ->
        Pair(houseId, filter)
    }.flatMapLatest { (currentHouseId, currentFilter) ->
        val (monthStart, monthEnd) = getMonthRange(currentFilter.year, currentFilter.month)

        // Repository'ga houseId filtrini beramiz
        roomRepository.getAllRooms(currentHouseId).map { roomList ->
            // Bazaga so'rovlarni bitta thread'da kutib turmaslik uchun coroutineScope ochamiz
            coroutineScope {
                roomList.map { room ->
                    // Har bir xonani parallel hisoblash uchun async ishlatamiz
                    async {
                        val totalCount = contractRepository.getContractCountForRoomInRange(
                            roomId = room.id,
                            monthStart = monthStart,
                            monthEnd = monthEnd,
                            houseId = currentHouseId
                        )

                        // Tariflar bo'yicha shartnomalar sonini ham parallel hisoblaymiz
                        val tariffDeferredList = room.tariffs.map { tariff ->
                            async {
                                tariff.id to contractRepository.getContractCountForTariffInRange(
                                    tariffId = tariff.id,
                                    monthStart = monthStart,
                                    monthEnd = monthEnd,
                                    houseId = currentHouseId
                                )
                            }
                        }
                        val byTariffMap = tariffDeferredList.awaitAll().toMap()

                        RoomWithStatus(
                            room = room,
                            activeTenantCount = totalCount,
                            activeTenantsByTariff = byTariffMap
                        )
                    }
                }.awaitAll() // Barcha xonalar hisoblab bo'lingach, birdiga UI ga chiqariladi
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    // Kategoriya statistikasi
    val categoryStats: StateFlow<List<CategoryStat>> = rooms
        .map { roomList ->
            RoomCategory.entries.map { cat ->
                val roomsOfCat = roomList.filter { it.room.category == cat }
                CategoryStat(
                    category = cat,
                    occupied = roomsOfCat.sumOf { it.activeTenantCount }, // TO'G'RILANDI: Band joylar soni joriy aktiv ijarachilar soniga teng
                    total = roomsOfCat.sumOf { it.room.totalCapacity }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Tashqaridan dinamik ravishda houseId ni o'zgartirish uchun funksiya (agar kerak bo'lsa)
     */
    fun updateHouseId(id: Int) {
        _houseId.value = id
    }

    fun updateFilter(year: Int, month: Int) {
        _filter.update { RoomFilter(year, month) }
    }

    fun addRoom(
        number: String,
        category: RoomCategory,
        floor: Int,
        tariffs: List<TariffDomain>,
    ) {
        viewModelScope.launch {
            val currentHouseId = _houseId.value
            val newRoom = RoomDomain(
                id = 0,
                houseId = currentHouseId, // TO'G'RILANDI: RoomDomain ichiga joriy ulanish berildi
                number = number,
                category = category,
                floor = floor,
                tariffs = tariffs
            )
            roomRepository.addRoom(newRoom)
        }
    }

    fun deleteRoom(room: RoomDomain) {
        viewModelScope.launch {
            roomRepository.deleteRoom(room)
        }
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
