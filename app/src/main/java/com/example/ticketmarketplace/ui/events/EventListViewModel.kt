package com.example.ticketmarketplace.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.AppError
import com.example.ticketmarketplace.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventListUiState(
    val query: String = "",
    val events: List<EventSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: AppError? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class EventListViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventListUiState())
    val uiState: StateFlow<EventListUiState> = _uiState.asStateFlow()

    // Debounced so we're not firing a request per keystroke, and
    // flatMapLatest so a slow response to an old query can't land after —
    // and overwrite — a newer one.
    private val queryFlow = MutableStateFlow<String?>(null)

    init {
        loadEvents()

        queryFlow
            .filterNotNull()
            .debounce(300)
            .distinctUntilChanged()
            .flatMapLatest { query -> flow { emit(fetch(query)) } }
            .onEach { result -> applyResult(result) { copy(isLoading = false) } }
            .launchIn(viewModelScope)
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query, isLoading = true, error = null)
        queryFlow.value = query
    }

    private fun loadEvents() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            applyResult(eventRepository.getEvents()) { copy(isLoading = false) }
        }
    }

    // Pull-to-refresh skips the debounce — it's an explicit action, not
    // typing — and just re-runs whatever's currently showing. Also the
    // retry action from the error state, since re-running the same fetch
    // is exactly what "retry" means here.
    fun refresh() {
        val query = _uiState.value.query
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, error = null)
            applyResult(fetch(query)) { copy(isRefreshing = false) }
        }
    }

    private suspend fun fetch(query: String): ApiResult<List<EventSummary>> =
        if (query.isBlank()) eventRepository.getEvents() else eventRepository.searchEvents(query)

    private inline fun applyResult(result: ApiResult<List<EventSummary>>, clearLoadingState: EventListUiState.() -> EventListUiState) {
        _uiState.value = when (result) {
            is ApiResult.Success -> _uiState.value.copy(events = result.data).clearLoadingState()
            is ApiResult.Failure -> _uiState.value.copy(error = result.error).clearLoadingState()
        }
    }
}
