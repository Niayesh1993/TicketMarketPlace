package com.example.ticketmarketplace.ui.events

import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.EventRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventListViewModelTest {

    private val eventRepository = mockk<EventRepository>()

    private val jazzNight = EventSummary(
        id = "evt-1",
        title = "Jazz Night",
        imageUrl = "https://example.com/jazz.png",
        startsAt = "2026-09-01T20:00:00Z",
        venueName = "Workshop Co-op"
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
    fun `loads events on init`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(listOf(jazzNight), state.events)
        assertEquals(null, state.errorMessage)
    }

    @Test
    fun `surfaces an error message when loading events fails`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Failure("Failed to load events.")

        val viewModel = EventListViewModel(eventRepository)

        assertEquals("Failed to load events.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `entering a search query calls searchEvents instead of getEvents`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
        coVerify(exactly = 1) { eventRepository.searchEvents("jazz") }
    }

    @Test
    fun `clearing the search query reloads all events`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))
        coEvery { eventRepository.searchEvents(any()) } returns ApiResult.Success(emptyList())

        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")
        viewModel.onQueryChange("")

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
        coVerify(exactly = 2) { eventRepository.getEvents() }
    }

    @Test
    fun `refresh re-fetches all events without setting isLoading`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        val viewModel = EventListViewModel(eventRepository)
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))

        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals(listOf(jazzNight), state.events)
        assertEquals(false, state.isRefreshing)
        assertEquals(false, state.isLoading)
    }

    @Test
    fun `refresh re-runs the active search rather than loading all events`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))
        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")

        viewModel.refresh()

        coVerify(exactly = 2) { eventRepository.searchEvents("jazz") }
        coVerify(exactly = 1) { eventRepository.getEvents() }
    }

    @Test
    fun `refresh surfaces an error without discarding isRefreshing state cleanly`() = runTest {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))
        val viewModel = EventListViewModel(eventRepository)
        coEvery { eventRepository.getEvents() } returns ApiResult.Failure("Failed to load events.")

        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals("Failed to load events.", state.errorMessage)
        assertEquals(false, state.isRefreshing)
    }
}
