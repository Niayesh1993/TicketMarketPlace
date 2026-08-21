package com.example.ticketmarketplace.ui.cart

import com.example.ticketmarketplace.data.model.CartLineUi
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.repository.CartRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CartBadgeViewModelTest {

    private val cartRepository = mockk<CartRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `itemCount sums quantities across all cart lines`() = runTest(UnconfinedTestDispatcher()) {
        val lines = listOf(
            CartLineUi("ticket-1", "Jazz Night", "GA", Money(2500, "USD"), quantity = 2),
            CartLineUi("ticket-2", "Techno Night", "VIP", Money(3300, "USD"), quantity = 1)
        )
        every { cartRepository.cartLines } returns MutableStateFlow(lines)

        val viewModel = CartBadgeViewModel(cartRepository)
        val job = launch { viewModel.itemCount.collect {} }

        assertEquals(3, viewModel.itemCount.value)
        job.cancel()
    }

    @Test
    fun `itemCount is zero for an empty cart`() = runTest(UnconfinedTestDispatcher()) {
        every { cartRepository.cartLines } returns MutableStateFlow(emptyList())

        val viewModel = CartBadgeViewModel(cartRepository)
        val job = launch { viewModel.itemCount.collect {} }

        assertEquals(0, viewModel.itemCount.value)
        job.cancel()
    }
}
