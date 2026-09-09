package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloCall
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.exception.DefaultApolloException
import com.benasher44.uuid.uuid4
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.AuthenticatedUserMutation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WalletRepositoryTest {

    private val apolloClient = mockk<ApolloClient>()
    private val sessionManager = SessionManager()
    private lateinit var repository: WalletRepository

    private val accessToken = "test-access-token"

    @Before
    fun setUp() {
        sessionManager.onLoggedIn(accessToken)
        repository = WalletRepository(apolloClient, sessionManager)
    }

    private fun stubAuthenticatedUser(
        error: String? = null,
        tickets: List<AuthenticatedUserMutation.TicketWallet> = emptyList()
    ) {
        val mutation = AuthenticatedUserMutation(accessToken)
        val call = mockk<ApolloCall<AuthenticatedUserMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val data = AuthenticatedUserMutation.Data(
            authenticatedUser = AuthenticatedUserMutation.AuthenticatedUser(
                error = error?.let { AuthenticatedUserMutation.Error(it) },
                user = if (error != null) null else AuthenticatedUserMutation.User(
                    id = "usr_1",
                    ticketWallet = tickets
                )
            )
        )
        val response = ApolloResponse.Builder(mutation, uuid4()).data(data).build()
        coEvery { call.execute() } returns response
    }

    @Test
    fun `getMyTickets maps the wallet tickets on success`() = runTest {
        stubAuthenticatedUser(
            tickets = listOf(
                AuthenticatedUserMutation.TicketWallet(
                    id = "ticket-1",
                    label = "GA",
                    priceCents = 2500,
                    currency = "USD",
                    barcode = "BARCODE123"
                )
            )
        )

        val result = repository.getMyTickets()

        assertTrue(result is ApiResult.Success)
        val tickets = (result as ApiResult.Success).data
        assertEquals(1, tickets.size)
        assertEquals("ticket-1", tickets[0].id)
        assertEquals("GA", tickets[0].label)
        assertEquals(2500, tickets[0].price.cents)
        assertEquals("USD", tickets[0].price.currency)
        assertEquals("BARCODE123", tickets[0].barcode)
    }

    @Test
    fun `getMyTickets returns an empty list when the wallet is empty`() = runTest {
        stubAuthenticatedUser(tickets = emptyList())

        val result = repository.getMyTickets()

        assertTrue(result is ApiResult.Success)
        assertTrue((result as ApiResult.Success).data.isEmpty())
    }

    @Test
    fun `getMyTickets returns Failure on domain error`() = runTest {
        stubAuthenticatedUser(error = "Couldn't load your tickets.")

        val result = repository.getMyTickets()

        assertTrue(result is ApiResult.Failure)
        assertEquals("Couldn't load your tickets.", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `getMyTickets returns Failure on transport-level GraphQL error`() = runTest {
        val mutation = AuthenticatedUserMutation(accessToken)
        val call = mockk<ApolloCall<AuthenticatedUserMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        val response = ApolloResponse.Builder(mutation, uuid4())
            .errors(listOf(Error.Builder("Network hiccup").build()))
            .build()
        coEvery { call.execute() } returns response

        val result = repository.getMyTickets()

        assertTrue(result is ApiResult.Failure)
        assertEquals("Network hiccup", (result as ApiResult.Failure).error.message)
    }

    // Regression test: before toApiResult() checked response.exception, a
    // genuine connectivity failure fell through to a Success with an empty
    // wallet list — silently claiming "no tickets" instead of surfacing
    // that the request never actually completed.
    @Test
    fun `getMyTickets returns a Network Failure instead of an empty success when there is no connection`() = runTest {
        val mutation = AuthenticatedUserMutation(accessToken)
        val call = mockk<ApolloCall<AuthenticatedUserMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        coEvery { call.execute() } returns ApolloResponse.Builder(mutation, uuid4())
            .exception(DefaultApolloException("Unable to resolve host"))
            .build()

        val result = repository.getMyTickets()

        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is AppError.Network)
    }
}
