package com.example.ticketmarketplace.ui.events

import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.repository.ApiResult
import com.example.ticketmarketplace.data.repository.EventRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventListViewModelTest {

    private val eventRepository = mockk<EventRepository>()

    // A single dispatcher shared by Dispatchers.Main and runTest's own
    // coroutine, so both use the same virtual clock. That's required here:
    // the ViewModel now debounces search input with a real delay(300), and
    // advanceTimeBy only fast-forwards work scheduled on the same
    // TestCoroutineScheduler it's driving.
    private val testDispatcher = UnconfinedTestDispatcher()

    private val jazzNight = EventSummary(
        id = "evt-1",
        title = "Jazz Night",
        imageUrl = "https://example.com/jazz.png",
        startsAt = "2026-09-01T20:00:00Z",
        venueName = "Workshop Co-op"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads events on init`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(listOf(jazzNight), state.events)
        assertEquals(null, state.errorMessage)
    }

    @Test
    fun `surfaces an error message when loading events fails`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Failure("Failed to load events.")

        val viewModel = EventListViewModel(eventRepository)

        assertEquals("Failed to load events.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `typing does not call searchEvents until the debounce window settles`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")

        // Still within the 300ms debounce window: no request fired yet, but
        // isLoading should already be true for instant UI feedback.
        coVerify(exactly = 0) { eventRepository.searchEvents("jazz") }
        assertEquals(true, viewModel.uiState.value.isLoading)

        advanceTimeBy(301)
        runCurrent()

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
        coVerify(exactly = 1) { eventRepository.searchEvents("jazz") }
    }

    @Test
    fun `rapid retyping within the debounce window only fetches the final query`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("j")
        viewModel.onQueryChange("ja")
        viewModel.onQueryChange("jaz")
        viewModel.onQueryChange("jazz")
        advanceTimeBy(301)
        runCurrent()

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
        coVerify(exactly = 1) { eventRepository.searchEvents("jazz") }
        coVerify(exactly = 0) { eventRepository.searchEvents("j") }
        coVerify(exactly = 0) { eventRepository.searchEvents("ja") }
        coVerify(exactly = 0) { eventRepository.searchEvents("jaz") }
    }

    // Regression test for the exact race condition flatMapLatest exists to
    // prevent: an early query's slow response must never be allowed to land
    // after — and overwrite — a later query's faster response.
    @Test
    fun `a slow response to a stale query never overwrites a newer query's results`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("ja") } coAnswers {
            delay(1000)
            ApiResult.Success(listOf(EventSummary("stale", "Stale Match", "", "", "")))
        }
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))

        val viewModel = EventListViewModel(eventRepository)

        viewModel.onQueryChange("ja")
        advanceTimeBy(301) // "ja" settles and its slow fetch begins
        runCurrent()

        viewModel.onQueryChange("jazz")
        advanceTimeBy(301) // "jazz" settles; flatMapLatest should cancel "ja"'s in-flight fetch
        runCurrent()

        advanceTimeBy(1000) // if "ja" weren't cancelled, its delay(1000) would resolve here
        runCurrent()

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
    }

    @Test
    fun `clearing the search query reloads all events`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))
        coEvery { eventRepository.searchEvents(any()) } returns ApiResult.Success(emptyList())

        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")
        advanceTimeBy(301)
        runCurrent()
        viewModel.onQueryChange("")
        advanceTimeBy(301)
        runCurrent()

        assertEquals(listOf(jazzNight), viewModel.uiState.value.events)
        coVerify(exactly = 2) { eventRepository.getEvents() }
    }

    @Test
    fun `refresh re-fetches all events immediately, without waiting for the debounce`() = runTest(testDispatcher) {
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
    fun `refresh re-runs the active search rather than loading all events`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(emptyList())
        coEvery { eventRepository.searchEvents("jazz") } returns ApiResult.Success(listOf(jazzNight))
        val viewModel = EventListViewModel(eventRepository)
        viewModel.onQueryChange("jazz")
        advanceTimeBy(301)
        runCurrent()

        viewModel.refresh()

        coVerify(exactly = 2) { eventRepository.searchEvents("jazz") }
        coVerify(exactly = 1) { eventRepository.getEvents() }
    }

    @Test
    fun `refresh surfaces an error and clears isRefreshing`() = runTest(testDispatcher) {
        coEvery { eventRepository.getEvents() } returns ApiResult.Success(listOf(jazzNight))
        val viewModel = EventListViewModel(eventRepository)
        coEvery { eventRepository.getEvents() } returns ApiResult.Failure("Failed to load events.")

        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals("Failed to load events.", state.errorMessage)
        assertEquals(false, state.isRefreshing)
    }
}
