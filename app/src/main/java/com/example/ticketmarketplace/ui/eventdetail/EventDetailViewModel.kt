package com.example.ticketmarketplace.ui.eventdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.EventDetail
import com.example.ticketmarketplace.data.model.TicketOption
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.CartRepository
import com.example.ticketmarketplace.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventDetailUiState(
    val isLoading: Boolean = true,
    val event: EventDetail? = null,
    val errorMessage: String? = null,
    val addingTicketId: String? = null
)

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val eventId: String = checkNotNull(savedStateHandle["eventId"]) {
        "EventDetailScreen requires an eventId nav argument"
    }

    private val _uiState = MutableStateFlow(EventDetailUiState())
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    // One-shot events for the snackbar — a StateFlow would re-show the same
    // message on rotation/recomposition, a SharedFlow with no replay won't.
    private val _snackbarMessages = MutableSharedFlow<String>()
    val snackbarMessages: SharedFlow<String> = _snackbarMessages

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = eventRepository.getEventDetail(eventId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(isLoading = false, event = result.data)
                is ApiResult.Failure -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    // Deliberately stays on this screen after adding — see PROMPTS.txt /
    // the app's design notes for why (lets the user add several ticket
    // tiers from the same event without being bounced to the cart).
    fun addToCart(ticket: TicketOption) {
        val eventTitle = _uiState.value.event?.title ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(addingTicketId = ticket.id)
            val result = cartRepository.addTicketToCart(ticket.id, eventTitle, ticket.label, ticket.price)
            when (result) {
                is ApiResult.Success -> _snackbarMessages.emit("Added ${ticket.label} to cart")
                is ApiResult.Failure -> _snackbarMessages.emit(result.message)
            }
            _uiState.value = _uiState.value.copy(addingTicketId = null)
        }
    }
}
