package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloClient
import com.example.ticketmarketplace.data.model.CartLineUi
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.AddTicketToCartMutation
import com.example.ticketmarketplace.graphql.CheckoutMutation
import com.example.ticketmarketplace.graphql.SaveCreditCardMutation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CartRepository @Inject constructor(
    private val apolloClient: ApolloClient,
    private val sessionManager: SessionManager
) {

    // The server returns one CartLine per ticket *unit* (see the schema's
    // CartLine docs: "each entry is one ticket unit"), so buying two units
    // of the same ticket comes back as two separate lines. We group them by
    // ticketId here so the UI shows one row with a quantity instead of
    // duplicate rows.
    private val _cartLines = MutableStateFlow<List<CartLineUi>>(emptyList())
    val cartLines: StateFlow<List<CartLineUi>> = _cartLines.asStateFlow()

    val cartTotalCents: Int
        get() = _cartLines.value.sumOf { it.price.cents * it.quantity }

    val cartCurrency: String
        get() = _cartLines.value.firstOrNull()?.price?.currency ?: "EUR"

    suspend fun addTicketToCart(ticketId: String): ApiResult<Unit> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(AddTicketToCartMutation(token, ticketId)).execute()
        val payload = response.data?.addTicketToCart

        return when {
            response.hasErrors() ->
                ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Couldn't add ticket to cart.")
            payload?.error != null ->
                ApiResult.Failure(payload.error.message ?: "Couldn't add ticket to cart.")
            else -> {
                val rawLines = payload?.cart?.lines.orEmpty()
                _cartLines.value = rawLines
                    .groupBy { it.ticketId }
                    .map { (_, lines) ->
                        val first = lines.first()
                        CartLineUi(
                            ticketId = first.ticketId,
                            eventTitle = first.eventTitle,
                            ticketLabel = first.ticketLabel,
                            price = Money(first.priceCents, first.currency),
                            quantity = lines.size
                        )
                    }
                ApiResult.Success(Unit)
            }
        }
    }

    fun removeLocally(ticketId: String) {
        // The schema (as documented) only exposes addTicketToCart, not a
        // remove/decrement mutation, so "Remove" here is a client-side-only
        // action for this POC — it won't be reflected on the server until
        // the next addTicketToCart call overwrites local state with the
        // server's cart. If a real remove mutation exists, swap this out.
        _cartLines.value = _cartLines.value.filterNot { it.ticketId == ticketId }
    }

    suspend fun checkout(creditCardNumber: String): ApiResult<Unit> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(CheckoutMutation(token, creditCardNumber)).execute()
        val payload = response.data?.checkout

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Payment failed.")
            payload?.error != null -> ApiResult.Failure(payload.error.message ?: "Payment failed.")
            else -> {
                _cartLines.value = emptyList()
                ApiResult.Success(Unit)
            }
        }
    }

    suspend fun saveCreditCard(creditCardNumber: String): ApiResult<Unit> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(SaveCreditCardMutation(token, creditCardNumber)).execute()
        val payload = response.data?.saveCreditCard

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Couldn't save card.")
            payload?.error != null -> ApiResult.Failure(payload.error.message ?: "Couldn't save card.")
            else -> ApiResult.Success(Unit)
        }
    }
}
