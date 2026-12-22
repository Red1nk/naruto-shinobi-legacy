package com.shinobilegacy.rpg.ui.screen.worldmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.domain.logic.TravelEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.TravelOrExploreOutcome
import com.shinobilegacy.rpg.domain.model.TravelPreview
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WorldMapViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val allLocations: List<WorldLocationDefinition> = saveRepository.getAllWorldLocations()

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val discoveredIds: StateFlow<Set<String>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptySet())
            else saveRepository.observeDiscoveredLocationIds(s.worldStateId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _selectedLocationId = MutableStateFlow<String?>(null)
    val selectedLocationId: StateFlow<String?> = _selectedLocationId.asStateFlow()

    private val _lastOutcome = MutableStateFlow<TravelOrExploreOutcome?>(null)
    val lastOutcome: StateFlow<TravelOrExploreOutcome?> = _lastOutcome.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun selectLocation(locationId: String) {
        _selectedLocationId.value = locationId
    }

    fun buildTravelPreview(
        sessionState: ActiveSessionState,
        destination: WorldLocationDefinition
    ): TravelPreview? {
        val current = allLocations.firstOrNull { it.id == sessionState.currentLocationId } ?: return null
        if (current.id == destination.id) return null
        val weather = TravelEngine.rollWeather(sessionState.calendar.season, destination.nation)
        return TravelEngine.calculateTravelPreview(
            from = current,
            to = destination,
            weather = weather,
            isRogue = sessionState.isRogue,
            wantedLevel = sessionState.wantedLevel
        )
    }

    fun travel(preview: TravelPreview) {
        viewModelScope.launch {
            when (val res = saveRepository.travelToLocation(slotId, preview)) {
                is OperationResult.Success -> {
                    _lastOutcome.value = res.value
                    _selectedLocationId.value = preview.destination.id
                }
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun exploreCurrent() {
        viewModelScope.launch {
            when (val res = saveRepository.exploreCurrentLocation(slotId)) {
                is OperationResult.Success -> _lastOutcome.value = res.value
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun visitClinic() {
        viewModelScope.launch {
            when (val res = saveRepository.visitMedicalClinic(slotId)) {
                is OperationResult.Success -> _feedback.value = res.value
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun defectBecomeRogue() {
        viewModelScope.launch {
            when (val res = saveRepository.defectBecomeRogue(slotId)) {
                is OperationResult.Success -> {
                    _feedback.value = res.value
                    _selectedLocationId.value = "rogue_whisper_cavern"
                }
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val slotId: String,
        private val saveRepository: SaveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorldMapViewModel(slotId, saveRepository) as T
        }
    }
}
