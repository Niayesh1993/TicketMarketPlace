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

    // The server has no remove/decrement mutation and no query to fetch the
    // current cart independently of a mutation response, so it can't be used
    // as a source of truth: it has no way to know about local removals, and
    // its "current cart" is actually the account's cart from every session
    // ever, not just this one. The cart therefore lives entirely client-side,
    // built up from local add/remove actions; addTicketToCart is only used
    // to confirm the add with the backend (inventory, etc.), not to read
    // state back from it.
    private val _cartLines = MutableStateFlow<List<CartLineUi>>(emptyList())
    val cartLines: StateFlow<List<CartLineUi>> = _cartLines.asStateFlow()

    val cartTotalCents: Int
        get() = _cartLines.value.sumOf { it.price.cents * it.quantity }

    val cartCurrency: String
        get() = _cartLines.value.firstOrNull()?.price?.currency ?: "EUR"

    suspend fun addTicketToCart(
        ticketId: String,
        eventTitle: String,
        ticketLabel: String,
        price: Money
    ): ApiResult<Unit> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(AddTicketToCartMutation(token, ticketId)).execute()
        val payload = response.data?.addTicketToCart

        return when {
            response.hasErrors() ->
                ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Couldn't add ticket to cart.")
            payload?.error != null ->
                ApiResult.Failure(payload.error.text ?: "Couldn't add ticket to cart.")
            else -> {
                val existing = _cartLines.value.firstOrNull { it.ticketId == ticketId }
                _cartLines.value = if (existing != null) {
                    _cartLines.value.map {
                        if (it.ticketId == ticketId) it.copy(quantity = it.quantity + 1) else it
                    }
                } else {
                    _cartLines.value + CartLineUi(ticketId, eventTitle, ticketLabel, price, quantity = 1)
                }
                ApiResult.Success(Unit)
            }
        }
    }

    fun removeLocally(ticketId: String) {
        // The schema (as documented) only exposes addTicketToCart, not a
        // remove/decrement mutation, so "Remove" here is a client-side-only
        // action for this POC — it's never sent to the backend.
        _cartLines.value = _cartLines.value.filterNot { it.ticketId == ticketId }
    }

    suspend fun checkout(creditCardNumber: String): ApiResult<Unit> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(CheckoutMutation(token, creditCardNumber)).execute()
        val payload = response.data?.checkout

        return when {
            response.hasErrors() -> ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Payment failed.")
            payload?.error != null -> ApiResult.Failure(payload.error.text ?: "Payment failed.")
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
            payload?.error != null -> ApiResult.Failure(payload.error.text ?: "Couldn't save card.")
            else -> ApiResult.Success(Unit)
        }
    }
}
