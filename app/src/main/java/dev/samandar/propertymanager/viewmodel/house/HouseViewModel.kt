package dev.samandar.propertymanager.viewmodel.house

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.House
import dev.samandar.propertymanager.domain.repository.HouseRepository
import dev.samandar.propertymanager.ui.screens.houseDashboard.HouseStats
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HouseUiState {
    object Loading : HouseUiState
    data class Success(val houses: List<HouseStats>) : HouseUiState
    data class Error(val message: String) : HouseUiState
}

sealed interface HouseUiEvent {
    object HouseAdded : HouseUiEvent
    object HouseUpdated : HouseUiEvent
    object HouseDeleted : HouseUiEvent
    data class ShowSnackbar(val message: String) : HouseUiEvent
}

@HiltViewModel
class HouseViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val houseRepository: HouseRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HouseUiState>(HouseUiState.Loading)
    val uiState: StateFlow<HouseUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<HouseUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    init {
        observeHouses()
    }

    private fun observeHouses() {
        _uiState.value = HouseUiState.Loading
        houseRepository.getHousesWithStats()
            .onEach { stats -> _uiState.value = HouseUiState.Success(stats) }
            .catch { e ->
                val errorMsg = e.localizedMessage
                    ?: appContext.getString(R.string.error_houses_load_failed)
                _uiState.value = HouseUiState.Error(errorMsg)
                _uiEvent.send(HouseUiEvent.ShowSnackbar(errorMsg))
            }
            .launchIn(viewModelScope)
    }

    fun addHouse(name: String, address: String) {
        val trimmedName = name.trim()
        val trimmedAddress = address.trim()

        if (trimmedName.isBlank()) {
            viewModelScope.launch {
                _uiEvent.send(HouseUiEvent.ShowSnackbar(appContext.getString(R.string.error_house_name_blank)))
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                houseRepository.insertHouse(House(id = 0, name = trimmedName, address = trimmedAddress))
            }.onSuccess {
                _uiEvent.send(HouseUiEvent.HouseAdded)
            }.onFailure { e ->
                _uiEvent.send(
                    HouseUiEvent.ShowSnackbar(
                        e.localizedMessage ?: appContext.getString(R.string.error_house_save_failed)
                    )
                )
            }
        }
    }

    fun updateHouse(house: House) {
        val trimmedHouse = house.copy(name = house.name.trim(), address = house.address.trim())

        if (trimmedHouse.name.isBlank()) {
            viewModelScope.launch {
                _uiEvent.send(HouseUiEvent.ShowSnackbar(appContext.getString(R.string.error_house_name_blank)))
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                houseRepository.updateHouse(trimmedHouse)
            }.onSuccess {
                _uiEvent.send(HouseUiEvent.HouseUpdated)
            }.onFailure { e ->
                _uiEvent.send(
                    HouseUiEvent.ShowSnackbar(
                        e.localizedMessage ?: appContext.getString(R.string.error_house_update_failed)
                    )
                )
            }
        }
    }

    fun deleteHouse(house: House) {
        viewModelScope.launch {
            runCatching {
                houseRepository.deleteHouse(house)
            }.onSuccess {
                _uiEvent.send(HouseUiEvent.HouseDeleted)
            }.onFailure { e ->
                _uiEvent.send(
                    HouseUiEvent.ShowSnackbar(
                        e.localizedMessage ?: appContext.getString(R.string.error_house_delete_failed)
                    )
                )
            }
        }
    }
}