package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloClient
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.LoginMutation
import com.example.ticketmarketplace.graphql.LogoutMutation
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apolloClient: ApolloClient,
    private val sessionManager: SessionManager
) {

    suspend fun login(username: String, password: String): ApiResult<Unit> {
        val response = apolloClient.mutation(LoginMutation(username, password)).execute()
        val payload = response.data?.login

        return when {
            response.hasErrors() ->
                ApiResult.Failure(response.errors?.firstOrNull()?.message ?: "Something went wrong. Please try again.")
            payload?.error != null ->
                ApiResult.Failure(payload.error.message ?: "Invalid username or password.")
            payload?.accessToken != null -> {
                sessionManager.onLoggedIn(payload.accessToken)
                ApiResult.Success(Unit)
            }
            else -> ApiResult.Failure("Unexpected response from server.")
        }
    }

    suspend fun logout() {
        val token = sessionManager.accessToken.value ?: return
        // Best-effort: even if the network call fails, clear the local session.
        runCatching { apolloClient.mutation(LogoutMutation(token)).execute() }
        sessionManager.onLoggedOut()
    }
}
