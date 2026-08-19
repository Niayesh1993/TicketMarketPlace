package com.example.ticketmarketplace.ui.cart

import androidx.lifecycle.ViewModel
import com.example.ticketmarketplace.data.model.CartLineUi
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository
) : ViewModel() {

    val cartLines: StateFlow<List<CartLineUi>> = cartRepository.cartLines

    val total: Money
        get() = Money(cartRepository.cartTotalCents, cartRepository.cartCurrency)

    fun removeLine(ticketId: String) {
        cartRepository.removeLocally(ticketId)
    }
}
