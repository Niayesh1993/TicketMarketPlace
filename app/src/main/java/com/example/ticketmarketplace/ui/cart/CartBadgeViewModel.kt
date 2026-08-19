package com.example.ticketmarketplace.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ticketmarketplace.data.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Small, separate ViewModel just for the cart badge count in the top bar —
 * it needs to be observable from the shared Scaffold in AppNavHost, which
 * sits above any single screen's own ViewModel.
 */
@HiltViewModel
class CartBadgeViewModel @Inject constructor(
    cartRepository: CartRepository
) : ViewModel() {
    val itemCount: StateFlow<Int> = cartRepository.cartLines
        .map { lines -> lines.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
}
