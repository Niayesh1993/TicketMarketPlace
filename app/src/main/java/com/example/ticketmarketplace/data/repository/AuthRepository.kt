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
        return apolloClient.mutation(LoginMutation(username, password)).execute().toApiResult(
            domainError = { data ->
                data.login.error?.text
                    ?: if (data.login.accessToken == null) "Unexpected response from server." else null
            },
            mapSuccess = { data -> sessionManager.onLoggedIn(data.login.accessToken!!) }
        )
    }

    suspend fun logout() {
        val token = sessionManager.accessToken.value ?: return
        // Best effort — clear the local session even if this call fails.
        runCatching { apolloClient.mutation(LogoutMutation(token)).execute() }
        sessionManager.onLoggedOut()
    }
}
