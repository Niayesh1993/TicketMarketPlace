package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloClient
import com.example.ticketmarketplace.data.model.Money
import com.example.ticketmarketplace.data.model.WalletTicketUi
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.AuthenticatedUserMutation
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WalletRepository @Inject constructor(
    private val apolloClient: ApolloClient,
    private val sessionManager: SessionManager
) {

    suspend fun getMyTickets(): ApiResult<List<WalletTicketUi>> {
        val token = sessionManager.requireAccessToken()
        val response = apolloClient.mutation(AuthenticatedUserMutation(token)).execute()
        val payload = response.data?.authenticatedUser

        return when {
            response.hasErrors() ->
                ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Couldn't load your tickets.")
            payload?.error != null ->
                ApiResult.Failure(payload.error.text ?: "Couldn't load your tickets.")
            else -> ApiResult.Success(
                payload?.user?.ticketWallet.orEmpty().map {
                    WalletTicketUi(
                        id = it.id,
                        label = it.label,
                        price = Money(it.priceCents, it.currency),
                        barcode = it.barcode
                    )
                }
            )
        }
    }
}
