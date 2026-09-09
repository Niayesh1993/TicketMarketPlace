package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloCall
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.exception.DefaultApolloException
import com.benasher44.uuid.uuid4
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.AddTicketToCartMutation
import com.example.ticketmarketplace.graphql.CheckoutMutation
import com.example.ticketmarketplace.graphql.SaveCreditCardMutation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// See the "removed line never reappears" tests below for the exact
// regression this covers — server has no remove mutation and no way to
// fetch the cart on its own, so it can't be treated as source of truth.
class CartRepositoryTest {

    private val apolloClient = mockk<ApolloClient>()
    private val sessionManager = SessionManager()
    private lateinit var repository: CartRepository

    private val accessToken = "test-access-token"

    @Before
    fun setUp() {
        sessionManager.onLoggedIn(accessToken)
        repository = CartRepository(apolloClient, sessionManager)
    }

    private fun stubAddTicketToCart(ticketId: String, errorText: String? = null) {
        val mutation = AddTicketToCartMutation(accessToken, ticketId)
        val call = mockk<ApolloCall<AddTicketToCartMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val data = AddTicketToCartMutation.Data(
            addTicketToCart = AddTicketToCartMutation.AddTicketToCart(
                error = errorText?.let { AddTicketToCartMutation.Error(it) }
            )
        )
        val response = ApolloResponse.Builder(mutation, uuid4()).data(data).build()
        coEvery { call.execute() } returns response
    }

    private fun stubAddTicketToCartTransportError(ticketId: String, errorMessage: String) {
        val mutation = AddTicketToCartMutation(accessToken, ticketId)
        val call = mockk<ApolloCall<AddTicketToCartMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val response = ApolloResponse.Builder(mutation, uuid4())
            .errors(listOf(Error.Builder(errorMessage).build()))
            .build()
        coEvery { call.execute() } returns response
    }

    private fun stubCheckout(cardNumber: String, errorText: String? = null) {
        val mutation = CheckoutMutation(accessToken, cardNumber)
        val call = mockk<ApolloCall<CheckoutMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val data = CheckoutMutation.Data(
            checkout = CheckoutMutation.Checkout(
                error = errorText?.let { CheckoutMutation.Error(it) }
            )
        )
        val response = ApolloResponse.Builder(mutation, uuid4()).data(data).build()
        coEvery { call.execute() } returns response
    }

    private fun stubSaveCreditCard(cardNumber: String, errorText: String? = null) {
        val mutation = SaveCreditCardMutation(accessToken, cardNumber)
        val call = mockk<ApolloCall<SaveCreditCardMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val data = SaveCreditCardMutation.Data(
            saveCreditCard = SaveCreditCardMutation.SaveCreditCard(
                error = errorText?.let { SaveCreditCardMutation.Error(it) }
            )
        )
        val response = ApolloResponse.Builder(mutation, uuid4()).data(data).build()
        coEvery { call.execute() } returns response
    }

    @Test
    fun `cartTotalCents and cartCurrency reflect the current lines`() = runTest {
        stubAddTicketToCart("ticket-1")
        stubAddTicketToCart("ticket-2")

        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        repository.addTicketToCart("ticket-2", "Techno Night", "VIP", Money(3300, "USD"))

        assertEquals(2500 * 2 + 3300, repository.cartTotalCents)
        assertEquals("USD", repository.cartCurrency)
    }

    @Test
    fun `cartTotalCents is zero and cartCurrency falls back to EUR for an empty cart`() {
        assertEquals(0, repository.cartTotalCents)
        assertEquals("EUR", repository.cartCurrency)
    }

    @Test
    fun `saveCreditCard succeeds without touching the cart`() = runTest {
        stubAddTicketToCart("ticket-1")
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        stubSaveCreditCard("4111111111111111")

        val result = repository.saveCreditCard("4111111111111111")

        assertTrue(result is ApiResult.Success)
        assertEquals(1, repository.cartLines.value.size)
    }

    @Test
    fun `saveCreditCard returns Failure on domain error`() = runTest {
        stubSaveCreditCard("4111111111111111", errorText = "Invalid card number")

        val result = repository.saveCreditCard("4111111111111111")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Invalid card number", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `saveCreditCard returns Failure on transport-level GraphQL error`() = runTest {
        val mutation = SaveCreditCardMutation(accessToken, "4111111111111111")
        val call = mockk<ApolloCall<SaveCreditCardMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        val response = ApolloResponse.Builder(mutation, uuid4())
            .errors(listOf(Error.Builder("Network hiccup").build()))
            .build()
        coEvery { call.execute() } returns response

        val result = repository.saveCreditCard("4111111111111111")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Network hiccup", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `addTicketToCart adds a new line on first add`() = runTest {
        stubAddTicketToCart("ticket-1")

        val result = repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        assertTrue(result is ApiResult.Success)
        val lines = repository.cartLines.value
        assertEquals(1, lines.size)
        assertEquals("ticket-1", lines[0].ticketId)
        assertEquals(1, lines[0].quantity)
    }

    @Test
    fun `addTicketToCart increments quantity when the same ticket is added again`() = runTest {
        stubAddTicketToCart("ticket-1")

        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        val lines = repository.cartLines.value
        assertEquals(1, lines.size)
        assertEquals(2, lines[0].quantity)
    }

    @Test
    fun `addTicketToCart returns Failure and leaves cart untouched on domain error`() = runTest {
        stubAddTicketToCart("ticket-1", errorText = "Sold out")

        val result = repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        assertTrue(result is ApiResult.Failure)
        assertEquals("Sold out", (result as ApiResult.Failure).error.message)
        assertTrue(repository.cartLines.value.isEmpty())
    }

    @Test
    fun `addTicketToCart returns Failure on transport-level GraphQL error`() = runTest {
        stubAddTicketToCartTransportError("ticket-1", "Network hiccup")

        val result = repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        assertTrue(result is ApiResult.Failure)
        assertEquals("Network hiccup", (result as ApiResult.Failure).error.message)
        assertTrue(repository.cartLines.value.isEmpty())
    }

    // Regression test for a real bug: before toApiResult() checked
    // response.exception, a genuine connectivity failure (no response at
    // all) fell through every when-branch here into the success path,
    // silently adding the ticket locally even though the server was never
    // actually told about it.
    @Test
    fun `addTicketToCart does not touch the cart when there is no connection`() = runTest {
        val mutation = AddTicketToCartMutation(accessToken, "ticket-1")
        val call = mockk<ApolloCall<AddTicketToCartMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        coEvery { call.execute() } returns ApolloResponse.Builder(mutation, uuid4())
            .exception(DefaultApolloException("Unable to resolve host"))
            .build()

        val result = repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is AppError.Network)
        assertTrue(repository.cartLines.value.isEmpty())
    }

    @Test
    fun `removeLocally removes the line without contacting the server`() = runTest {
        stubAddTicketToCart("ticket-1")
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        repository.removeLocally("ticket-1")

        assertTrue(repository.cartLines.value.isEmpty())
    }

    // Regression test: the server's cart used to get treated as
    // authoritative, so a removed line came right back on the next add.
    @Test
    fun `a removed ticket does not reappear when a different ticket is added afterward`() = runTest {
        stubAddTicketToCart("ticket-1")
        stubAddTicketToCart("ticket-2")

        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        repository.removeLocally("ticket-1")
        repository.addTicketToCart("ticket-2", "Techno Night", "VIP", Money(3300, "USD"))

        val lines = repository.cartLines.value
        assertEquals(1, lines.size)
        assertEquals("ticket-2", lines[0].ticketId)
        assertEquals(1, lines[0].quantity)
    }

    @Test
    fun `checkout clears the cart on success`() = runTest {
        stubAddTicketToCart("ticket-1")
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        stubCheckout("4111111111111111")

        val result = repository.checkout("4111111111111111")

        assertTrue(result is ApiResult.Success)
        assertTrue(repository.cartLines.value.isEmpty())
    }

    @Test
    fun `checkout returns Failure and keeps the cart on payment error`() = runTest {
        stubAddTicketToCart("ticket-1")
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))
        stubCheckout("4111111111111111", errorText = "Card declined")

        val result = repository.checkout("4111111111111111")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Card declined", (result as ApiResult.Failure).error.message)
        assertEquals(1, repository.cartLines.value.size)
    }

    // The most important regression test in this file: before
    // toApiResult() checked response.exception, a real connectivity
    // failure during checkout fell through into the success branch here —
    // clearing the cart and telling the user their payment went through
    // when it never actually reached the server.
    @Test
    fun `checkout does not clear the cart when there is no connection`() = runTest {
        stubAddTicketToCart("ticket-1")
        repository.addTicketToCart("ticket-1", "Jazz Night", "GA", Money(2500, "USD"))

        val mutation = CheckoutMutation(accessToken, "4111111111111111")
        val call = mockk<ApolloCall<CheckoutMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        coEvery { call.execute() } returns ApolloResponse.Builder(mutation, uuid4())
            .exception(DefaultApolloException("Unable to resolve host"))
            .build()

        val result = repository.checkout("4111111111111111")

        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is AppError.Network)
        assertEquals(1, repository.cartLines.value.size)
    }
}
