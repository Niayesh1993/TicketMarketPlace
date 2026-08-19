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
        val response = apolloClient.query(EventsQuery()).execute()
        val result = response.data?.events

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Failed to load events.")
            result?.error != null -> ApiResult.Failure(result.error.message ?: "Failed to load events.")
            else -> ApiResult.Success(result?.events.orEmpty().map { it.eventSummaryFields.toDomain() })
        }
    }

    suspend fun searchEvents(query: String): ApiResult<List<EventSummary>> {
        val response = apolloClient.query(SearchEventsQuery(query)).execute()
        val result = response.data?.searchEvents

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Search failed.")
            result?.error != null -> ApiResult.Failure(result.error.message ?: "Search failed.")
            else -> ApiResult.Success(result?.events.orEmpty().map { it.eventSummaryFields.toDomain() })
        }
    }

    suspend fun getEventDetail(id: String): ApiResult<EventDetail> {
        val response = apolloClient.query(EventDetailQuery(id)).execute()
        val result = response.data?.event

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Failed to load event.")
            result?.error != null -> ApiResult.Failure(result.error.message ?: "Event not found.")
            result?.event != null -> ApiResult.Success(result.event.eventDetailFields.toDomain())
            else -> ApiResult.Failure("Event not found.")
        }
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
