package com.example.ticketmarketplace.ui.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CheckoutUiState(
    val cardNumber: String = "",
    val saveCard: Boolean = false,
    val isPaying: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    val total: Money
        get() = Money(cartRepository.cartTotalCents, cartRepository.cartCurrency)

    fun onCardNumberChange(value: String) {
        _uiState.value = _uiState.value.copy(cardNumber = value, errorMessage = null)
    }

    fun onSaveCardToggle(value: Boolean) {
        _uiState.value = _uiState.value.copy(saveCard = value)
    }

    fun pay(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.cardNumber.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Enter a card number.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isPaying = true, errorMessage = null)

            if (state.saveCard) {
                // Best-effort: a failed "save for next time" shouldn't block
                // an otherwise successful purchase.
                cartRepository.saveCreditCard(state.cardNumber)
            }

            when (val result = cartRepository.checkout(state.cardNumber)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(isPaying = false)
                    onSuccess()
                }
                is ApiResult.Failure -> {
                    _uiState.value = _uiState.value.copy(isPaying = false, errorMessage = result.message)
                }
            }
        }
    }
}
