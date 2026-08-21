package com.example.ticketmarketplace.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.repository.ApiResult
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
    val errorMessage: String? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class EventListViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventListUiState())
    val uiState: StateFlow<EventListUiState> = _uiState.asStateFlow()

    // Typed queries flow through here rather than being fetched directly from
    // onQueryChange. debounce() avoids firing a request per keystroke, and
    // flatMapLatest cancels the in-flight fetch for a now-stale query the
    // moment a newer one arrives — without it, a slow response to an early
    // keystroke ("ja") could resolve after a faster response to a later one
    // ("jazz") and overwrite it with stale results.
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
        _uiState.value = _uiState.value.copy(query = query, isLoading = true, errorMessage = null)
        queryFlow.value = query
    }

    fun loadEvents() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            applyResult(eventRepository.getEvents()) { copy(isLoading = false) }
        }
    }

    // Pull-to-refresh: bypasses the debounce above (it's an explicit action,
    // not typing) and re-runs whichever fetch is currently active — all
    // events, or the current search — without the full-screen loading state,
    // so the existing list stays visible under the refresh indicator.
    fun refresh() {
        val query = _uiState.value.query
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, errorMessage = null)
            applyResult(fetch(query)) { copy(isRefreshing = false) }
        }
    }

    private suspend fun fetch(query: String): ApiResult<List<EventSummary>> =
        if (query.isBlank()) eventRepository.getEvents() else eventRepository.searchEvents(query)

    private inline fun applyResult(result: ApiResult<List<EventSummary>>, clearLoadingState: EventListUiState.() -> EventListUiState) {
        _uiState.value = when (result) {
            is ApiResult.Success -> _uiState.value.copy(events = result.data).clearLoadingState()
            is ApiResult.Failure -> _uiState.value.copy(errorMessage = result.message).clearLoadingState()
        }
    }
}
