package com.example.ticketmarketplace.ui.wallet

import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.model.WalletTicketUi
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.AppError
import com.example.ticketmarketplace.data.repository.WalletRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModelTest {

    private val walletRepository = mockk<WalletRepository>()

    private val ownedTicket = WalletTicketUi(
        id = "ticket-1",
        label = "GA",
        price = Money(2500, "USD"),
        barcode = "BARCODE123"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads the wallet on init`() = runTest {
        coEvery { walletRepository.getMyTickets() } returns ApiResult.Success(listOf(ownedTicket))

        val viewModel = WalletViewModel(walletRepository)

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(listOf(ownedTicket), state.tickets)
        assertEquals(null, state.error)
    }

    @Test
    fun `surfaces an error message when loading the wallet fails`() = runTest {
        coEvery { walletRepository.getMyTickets() } returns ApiResult.Failure(AppError.Validation("Couldn't load your tickets."))

        val viewModel = WalletViewModel(walletRepository)

        assertEquals("Couldn't load your tickets.", viewModel.uiState.value.error?.message)
    }

    // The UI only shows a retry button for a Network failure, so the exact
    // AppError subtype has to survive all the way into the UI state, not
    // just its message — this pins that down.
    @Test
    fun `a Network failure keeps its type, not just its message`() = runTest {
        coEvery { walletRepository.getMyTickets() } returns ApiResult.Failure(AppError.Network("No internet connection."))

        val viewModel = WalletViewModel(walletRepository)

        assertTrue(viewModel.uiState.value.error is AppError.Network)
    }

    @Test
    fun `load can be called again to refresh`() = runTest {
        coEvery { walletRepository.getMyTickets() } returns ApiResult.Success(emptyList())
        val viewModel = WalletViewModel(walletRepository)
        coEvery { walletRepository.getMyTickets() } returns ApiResult.Success(listOf(ownedTicket))

        viewModel.load()

        assertEquals(listOf(ownedTicket), viewModel.uiState.value.tickets)
    }
}
