package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloClient
import com.example.ticketmarketplace.data.model.EventDetail
import com.example.ticketmarketplace.data.model.EventSummary
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.model.TicketOption
import com.example.ticketmarketplace.data.network.NetworkConfig
import com.example.ticketmarketplace.graphql.EventDetailQuery
import com.example.ticketmarketplace.graphql.EventsQuery
import com.example.ticketmarketplace.graphql.SearchEventsQuery
import com.example.ticketmarketplace.graphql.fragment.EventDetailFields
import com.example.ticketmarketplace.graphql.fragment.EventSummaryFields
import com.example.ticketmarketplace.graphql.fragment.TicketFields
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepository @Inject constructor(
    private val apolloClient: ApolloClient
) {

    suspend fun getEvents(): ApiResult<List<EventSummary>> {
        return apolloClient.query(EventsQuery()).execute().toApiResult(
            domainError = { it.events.error?.text },
            mapSuccess = { it.events.events.map { event -> event.eventSummaryFields.toDomain() } }
        )
    }

    suspend fun searchEvents(query: String): ApiResult<List<EventSummary>> {
        return apolloClient.query(SearchEventsQuery(query)).execute().toApiResult(
            domainError = { it.searchEvents.error?.text },
            mapSuccess = { it.searchEvents.events.map { event -> event.eventSummaryFields.toDomain() } }
        )
    }

    suspend fun getEventDetail(id: String): ApiResult<EventDetail> {
        return apolloClient.query(EventDetailQuery(id)).execute().toApiResult(
            domainError = { it.event.error?.text ?: if (it.event.event == null) "Event not found." else null },
            mapSuccess = { it.event.event!!.eventDetailFields.toDomain() }
        )
    }
}

private fun EventSummaryFields.toDomain() = EventSummary(
    id = id,
    title = title,
    imageUrl = NetworkConfig.emulatorSafeUrl(imageUrl),
    startsAt = startsAt,
    venueName = venue.name
)

private fun EventDetailFields.toDomain() = EventDetail(
    id = id,
    title = title,
    description = description,
    imageUrl = NetworkConfig.emulatorSafeUrl(imageUrl),
    startsAt = startsAt,
    venueName = venue.name,
    tickets = tickets.map { it.ticketFields.toDomain() }
)

private fun TicketFields.toDomain() = TicketOption(
    id = id,
    label = label,
    price = Money(priceCents, currency),
    quantityAvailable = quantityAvailable
)
