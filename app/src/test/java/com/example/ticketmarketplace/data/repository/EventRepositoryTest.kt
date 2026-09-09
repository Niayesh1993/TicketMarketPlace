package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloCall
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.exception.DefaultApolloException
import com.benasher44.uuid.uuid4
import com.example.ticketmarketplace.graphql.EventDetailQuery
import com.example.ticketmarketplace.graphql.EventsQuery
import com.example.ticketmarketplace.graphql.SearchEventsQuery
import com.example.ticketmarketplace.graphql.fragment.EventDetailFields
import com.example.ticketmarketplace.graphql.fragment.EventSummaryFields
import com.example.ticketmarketplace.graphql.fragment.TicketFields
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EventRepositoryTest {

    private val apolloClient = mockk<ApolloClient>()
    private lateinit var repository: EventRepository

    private val jazzNightSummary = EventSummaryFields(
        id = "evt-1",
        title = "Jazz Night",
        imageUrl = "http://localhost:4000/jazz.png",
        startsAt = "2026-09-01T20:00:00Z",
        venue = EventSummaryFields.Venue(id = "venue-1", name = "Workshop Co-op")
    )

    @Before
    fun setUp() {
        repository = EventRepository(apolloClient)
    }

    @Test
    fun `getEvents maps events and rewrites image URLs for the emulator`() = runTest {
        val query = EventsQuery()
        val call = mockk<ApolloCall<EventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = EventsQuery.Data(
            events = EventsQuery.Events(
                error = null,
                events = listOf(EventsQuery.Event(__typename = "Event", eventSummaryFields = jazzNightSummary))
            )
        )
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.getEvents()

        assertTrue(result is ApiResult.Success)
        val events = (result as ApiResult.Success).data
        assertEquals(1, events.size)
        assertEquals("evt-1", events[0].id)
        assertEquals("Jazz Night", events[0].title)
        assertEquals("http://10.0.2.2:4000/jazz.png", events[0].imageUrl)
        assertEquals("Workshop Co-op", events[0].venueName)
    }

    @Test
    fun `getEvents returns Failure on domain error`() = runTest {
        val query = EventsQuery()
        val call = mockk<ApolloCall<EventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = EventsQuery.Data(events = EventsQuery.Events(error = EventsQuery.Error("Server unavailable"), events = emptyList()))
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.getEvents()

        assertTrue(result is ApiResult.Failure)
        assertEquals("Server unavailable", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `getEvents returns Failure on transport-level GraphQL error`() = runTest {
        val query = EventsQuery()
        val call = mockk<ApolloCall<EventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val response = ApolloResponse.Builder(query, uuid4())
            .errors(listOf(Error.Builder("Network hiccup").build()))
            .build()
        coEvery { call.execute() } returns response

        val result = repository.getEvents()

        assertTrue(result is ApiResult.Failure)
        assertEquals("Network hiccup", (result as ApiResult.Failure).error.message)
    }

    // Regression test: before toApiResult() checked response.exception, a
    // genuine connectivity failure (airplane mode, no signal) fell through
    // to a Success with an empty list — the app just showed "No events
    // found" instead of any indication the request had failed.
    @Test
    fun `getEvents returns a Network Failure instead of an empty success when there is no connection`() = runTest {
        val query = EventsQuery()
        val call = mockk<ApolloCall<EventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4())
            .exception(DefaultApolloException("Unable to resolve host"))
            .build()

        val result = repository.getEvents()

        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is AppError.Network)
    }

    @Test
    fun `searchEvents maps matching events`() = runTest {
        val query = SearchEventsQuery("jazz")
        val call = mockk<ApolloCall<SearchEventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = SearchEventsQuery.Data(
            searchEvents = SearchEventsQuery.SearchEvents(
                error = null,
                events = listOf(SearchEventsQuery.Event(__typename = "Event", eventSummaryFields = jazzNightSummary))
            )
        )
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.searchEvents("jazz")

        assertTrue(result is ApiResult.Success)
        assertEquals(1, (result as ApiResult.Success).data.size)
    }

    @Test
    fun `searchEvents returns Failure on domain error`() = runTest {
        val query = SearchEventsQuery("jazz")
        val call = mockk<ApolloCall<SearchEventsQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = SearchEventsQuery.Data(searchEvents = SearchEventsQuery.SearchEvents(error = SearchEventsQuery.Error("Search failed."), events = emptyList()))
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.searchEvents("jazz")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Search failed.", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `getEventDetail maps the event and its tickets`() = runTest {
        val query = EventDetailQuery("evt-1")
        val call = mockk<ApolloCall<EventDetailQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val detailFields = EventDetailFields(
            id = "evt-1",
            title = "Jazz Night",
            description = "A jazz event",
            imageUrl = "http://localhost:4000/jazz.png",
            startsAt = "2026-09-01T20:00:00Z",
            venue = EventDetailFields.Venue(id = "venue-1", name = "Workshop Co-op"),
            tickets = listOf(
                EventDetailFields.Ticket(
                    __typename = "Ticket",
                    ticketFields = TicketFields(id = "ticket-1", label = "GA", priceCents = 2500, currency = "USD", quantityAvailable = 12)
                )
            )
        )
        val data = EventDetailQuery.Data(
            event = EventDetailQuery.Event(error = null, event = EventDetailQuery.Event1(__typename = "Event", eventDetailFields = detailFields))
        )
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.getEventDetail("evt-1")

        assertTrue(result is ApiResult.Success)
        val event = (result as ApiResult.Success).data
        assertEquals("evt-1", event.id)
        assertEquals(1, event.tickets.size)
        assertEquals("GA", event.tickets[0].label)
        assertEquals(2500, event.tickets[0].price.cents)
    }

    @Test
    fun `getEventDetail returns Failure when the event is not found`() = runTest {
        val query = EventDetailQuery("missing")
        val call = mockk<ApolloCall<EventDetailQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = EventDetailQuery.Data(event = EventDetailQuery.Event(error = null, event = null))
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.getEventDetail("missing")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Event not found.", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `getEventDetail returns Failure on domain error`() = runTest {
        val query = EventDetailQuery("evt-1")
        val call = mockk<ApolloCall<EventDetailQuery.Data>>()
        every { apolloClient.query(query) } returns call
        val data = EventDetailQuery.Data(event = EventDetailQuery.Event(error = EventDetailQuery.Error("Event not found."), event = null))
        coEvery { call.execute() } returns ApolloResponse.Builder(query, uuid4()).data(data).build()

        val result = repository.getEventDetail("evt-1")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Event not found.", (result as ApiResult.Failure).error.message)
    }
}
