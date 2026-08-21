package com.example.ticketmarketplace.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventListUiState(
    val query: String = "",
    val events: List<EventSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class EventListViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventListUiState())
    val uiState: StateFlow<EventListUiState> = _uiState.asStateFlow()

    init {
        loadEvents()
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
        if (query.isBlank()) loadEvents() else search(query)
    }

    fun loadEvents() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            applyResult(eventRepository.getEvents()) { copy(isLoading = false) }
        }
    }

    private fun search(query: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            applyResult(eventRepository.searchEvents(query)) { copy(isLoading = false) }
        }
    }

    // Pull-to-refresh: re-runs whichever fetch is currently active (all events,
    // or the current search) without showing the full-screen loading state, so
    // the existing list stays visible under the refresh indicator.
    fun refresh() {
        val query = _uiState.value.query
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, errorMessage = null)
            val result = if (query.isBlank()) eventRepository.getEvents() else eventRepository.searchEvents(query)
            applyResult(result) { copy(isRefreshing = false) }
        }
    }

    private inline fun applyResult(result: ApiResult<List<EventSummary>>, clearLoadingState: EventListUiState.() -> EventListUiState) {
        _uiState.value = when (result) {
            is ApiResult.Success -> _uiState.value.copy(events = result.data).clearLoadingState()
            is ApiResult.Failure -> _uiState.value.copy(errorMessage = result.message).clearLoadingState()
        }
    }
}
