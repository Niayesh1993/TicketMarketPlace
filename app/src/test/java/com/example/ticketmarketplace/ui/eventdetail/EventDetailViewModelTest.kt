package com.example.ticketmarketplace.ui.eventdetail

import androidx.lifecycle.SavedStateHandle
import com.example.ticketmarketplace.data.model.EventDetail
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.model.TicketOption
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.AppError
import com.example.ticketmarketplace.data.repository.CartRepository
import com.example.ticketmarketplace.data.repository.EventRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModelTest {

    private val eventRepository = mockk<EventRepository>()
    private val cartRepository = mockk<CartRepository>()

    private val gaTicket = TicketOption(
        id = "ticket-1",
        label = "GA",
        price = Money(2500, "USD"),
        quantityAvailable = 12
    )

    private val eventDetail = EventDetail(
        id = "evt-1",
        title = "Jazz Night",
        description = "A jazz event",
        imageUrl = "https://example.com/image.png",
        startsAt = "2026-09-01T20:00:00Z",
        venueName = "Workshop Co-op",
        tickets = listOf(gaTicket)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): EventDetailViewModel {
        val savedStateHandle = SavedStateHandle(mapOf("eventId" to "evt-1"))
        return EventDetailViewModel(savedStateHandle, eventRepository, cartRepository)
    }

    @Test(expected = IllegalStateException::class)
    fun `throws immediately when the eventId nav argument is missing`() {
        EventDetailViewModel(SavedStateHandle(), eventRepository, cartRepository)
    }

    @Test
    fun `loads event detail successfully on init`() = runTest {
        coEvery { eventRepository.getEventDetail("evt-1") } returns ApiResult.Success(eventDetail)

        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(eventDetail, state.event)
        assertNull(state.errorMessage)
    }

    @Test
    fun `surfaces an error message when loading the event fails`() = runTest {
        coEvery { eventRepository.getEventDetail("evt-1") } returns ApiResult.Failure(AppError.Validation("Event not found."))

        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.event)
        assertEquals("Event not found.", state.errorMessage)
    }

    @Test
    fun `addToCart on success calls the repository with the ticket's details and emits a confirmation`() =
        runTest(UnconfinedTestDispatcher()) {
        coEvery { eventRepository.getEventDetail("evt-1") } returns ApiResult.Success(eventDetail)
        coEvery {
            cartRepository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        } returns ApiResult.Success(Unit)

        val viewModel = createViewModel()
        val messages = mutableListOf<String>()
        val collectJob = launch { viewModel.snackbarMessages.collect { messages.add(it) } }

        viewModel.addToCart(gaTicket)

        assertEquals(listOf("Added GA to cart"), messages)
        assertNull(viewModel.uiState.value.addingTicketId)
        coVerify(exactly = 1) {
            cartRepository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        }
        collectJob.cancel()
    }

    @Test
    fun `addToCart on failure emits the repository's error message`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { eventRepository.getEventDetail("evt-1") } returns ApiResult.Success(eventDetail)
        coEvery {
            cartRepository.addTicketToCart(any(), any(), any(), any())
        } returns ApiResult.Failure(AppError.Validation("Sold out"))

        val viewModel = createViewModel()
        val messages = mutableListOf<String>()
        val collectJob = launch { viewModel.snackbarMessages.collect { messages.add(it) } }

        viewModel.addToCart(gaTicket)

        assertEquals(listOf("Sold out"), messages)
        assertNull(viewModel.uiState.value.addingTicketId)
        collectJob.cancel()
    }
}
