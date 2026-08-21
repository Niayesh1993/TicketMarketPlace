package com.example.ticketmarketplace.ui.cart

import com.example.ticketmarketplace.data.model.CartLineUi
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.repository.CartRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CartViewModelTest {

    private val cartRepository = mockk<CartRepository>()
    private lateinit var viewModel: CartViewModel

    private val cartLine = CartLineUi(
        ticketId = "ticket-1",
        eventTitle = "Jazz Night",
        ticketLabel = "GA",
        price = Money(2500, "USD"),
        quantity = 2
    )

    @Before
    fun setUp() {
        every { cartRepository.cartLines } returns MutableStateFlow(listOf(cartLine))
        every { cartRepository.cartTotalCents } returns 5000
        every { cartRepository.cartCurrency } returns "USD"
        viewModel = CartViewModel(cartRepository)
    }

    @Test
    fun `cartLines exposes the repository's current lines`() {
        assertEquals(listOf(cartLine), viewModel.cartLines.value)
    }

    @Test
    fun `total reads from the cart repository`() {
        assertEquals(5000, viewModel.total.cents)
        assertEquals("USD", viewModel.total.currency)
    }

    @Test
    fun `removeLine delegates to the repository`() {
        every { cartRepository.removeLocally("ticket-1") } returns Unit

        viewModel.removeLine("ticket-1")

        verify(exactly = 1) { cartRepository.removeLocally("ticket-1") }
    }
}
