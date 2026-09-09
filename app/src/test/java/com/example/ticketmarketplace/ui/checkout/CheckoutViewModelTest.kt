package com.example.ticketmarketplace.ui.checkout

import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.AppError
import com.example.ticketmarketplace.data.repository.CartRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModelTest {

    private val cartRepository = mockk<CartRepository>()
    private lateinit var viewModel: CheckoutViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { cartRepository.cartTotalCents } returns 5074
        every { cartRepository.cartCurrency } returns "USD"
        viewModel = CheckoutViewModel(cartRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `total reads from the cart repository`() {
        assertEquals(5074, viewModel.total.cents)
        assertEquals("USD", viewModel.total.currency)
    }

    @Test
    fun `pay with a blank card number shows a validation error and never calls the repository`() = runTest {
        viewModel.onCardNumberChange("")

        var onSuccessCalled = false
        viewModel.pay { onSuccessCalled = true }

        assertEquals("Enter a card number.", viewModel.uiState.value.errorMessage)
        assertFalse(onSuccessCalled)
        coVerify(exactly = 0) { cartRepository.checkout(any()) }
    }

    @Test
    fun `pay on success clears loading and invokes onSuccess`() = runTest {
        viewModel.onCardNumberChange("4111111111111111")
        coEvery { cartRepository.checkout("4111111111111111") } returns ApiResult.Success(Unit)

        var onSuccessCalled = false
        viewModel.pay { onSuccessCalled = true }

        assertFalse(viewModel.uiState.value.isPaying)
        assertEquals(true, onSuccessCalled)
        coVerify(exactly = 0) { cartRepository.saveCreditCard(any()) }
    }

    @Test
    fun `pay on failure surfaces the repository's error message`() = runTest {
        viewModel.onCardNumberChange("4111111111111111")
        coEvery { cartRepository.checkout("4111111111111111") } returns ApiResult.Failure(AppError.Validation("Card declined"))

        var onSuccessCalled = false
        viewModel.pay { onSuccessCalled = true }

        assertEquals("Card declined", viewModel.uiState.value.errorMessage)
        assertFalse(onSuccessCalled)
    }

    @Test
    fun `pay with save-card enabled saves the card before checking out`() = runTest {
        viewModel.onCardNumberChange("4111111111111111")
        viewModel.onSaveCardToggle(true)
        coEvery { cartRepository.saveCreditCard("4111111111111111") } returns ApiResult.Success(Unit)
        coEvery { cartRepository.checkout("4111111111111111") } returns ApiResult.Success(Unit)

        viewModel.pay {}

        coVerify(exactly = 1) { cartRepository.saveCreditCard("4111111111111111") }
    }
}
