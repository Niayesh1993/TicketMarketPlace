package com.example.ticketmarketplace.ui.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.WalletTicketUi
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WalletUiState(
    val isLoading: Boolean = true,
    val tickets: List<WalletTicketUi> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    // Public so the screen can refresh (e.g. via pull-to-refresh, or simply
    // re-entering this tab after a checkout navigates here).
    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = walletRepository.getMyTickets()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(isLoading = false, tickets = result.data)
                is ApiResult.Failure -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }
}
