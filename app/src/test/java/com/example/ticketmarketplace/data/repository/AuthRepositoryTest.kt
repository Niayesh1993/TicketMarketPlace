package com.example.ticketmarketplace.data.repository

import com.apollographql.apollo.ApolloCall
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.exception.DefaultApolloException
import com.benasher44.uuid.uuid4
import com.example.ticketmarketplace.data.session.SessionManager
import com.example.ticketmarketplace.graphql.LoginMutation
import com.example.ticketmarketplace.graphql.LogoutMutation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private val apolloClient = mockk<ApolloClient>()
    private val sessionManager = SessionManager()
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        repository = AuthRepository(apolloClient, sessionManager)
    }

    private fun stubLogin(username: String, password: String, accessToken: String? = null, errorText: String? = null) {
        val mutation = LoginMutation(username, password)
        val call = mockk<ApolloCall<LoginMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call

        val data = LoginMutation.Data(
            login = LoginMutation.Login(
                error = errorText?.let { LoginMutation.Error(it) },
                accessToken = accessToken
            )
        )
        val response = ApolloResponse.Builder(mutation, uuid4()).data(data).build()
        coEvery { call.execute() } returns response
    }

    @Test
    fun `login on success stores the access token and returns Success`() = runTest {
        stubLogin("ada", "chartreuse", accessToken = "token-abc")

        val result = repository.login("ada", "chartreuse")

        assertTrue(result is ApiResult.Success)
        assertTrue(sessionManager.isLoggedIn)
        assertEquals("token-abc", sessionManager.accessToken.value)
    }

    @Test
    fun `login returns Failure and does not log in on domain error`() = runTest {
        stubLogin("ada", "wrong-password", errorText = "Invalid username or password.")

        val result = repository.login("ada", "wrong-password")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Invalid username or password.", (result as ApiResult.Failure).error.message)
        assertFalse(sessionManager.isLoggedIn)
    }

    @Test
    fun `login returns Failure on transport-level GraphQL error`() = runTest {
        val mutation = LoginMutation("ada", "chartreuse")
        val call = mockk<ApolloCall<LoginMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        val response = ApolloResponse.Builder(mutation, uuid4())
            .errors(listOf(Error.Builder("Network hiccup").build()))
            .build()
        coEvery { call.execute() } returns response

        val result = repository.login("ada", "chartreuse")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Network hiccup", (result as ApiResult.Failure).error.message)
        assertFalse(sessionManager.isLoggedIn)
    }

    // Regression test: before toApiResult() checked response.exception, a
    // genuine connectivity failure fell through to a generic "Unexpected
    // response from server." message instead of anything mentioning the
    // connection — this is the exact bug reported: no useful message shown
    // when the device has no network.
    @Test
    fun `login returns a Network Failure when there is no connection`() = runTest {
        val mutation = LoginMutation("ada", "chartreuse")
        val call = mockk<ApolloCall<LoginMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        coEvery { call.execute() } returns ApolloResponse.Builder(mutation, uuid4())
            .exception(DefaultApolloException("Unable to resolve host"))
            .build()

        val result = repository.login("ada", "chartreuse")

        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is AppError.Network)
        assertFalse(sessionManager.isLoggedIn)
    }

    @Test
    fun `login returns Failure when the server sends neither an error nor a token`() = runTest {
        stubLogin("ada", "chartreuse")

        val result = repository.login("ada", "chartreuse")

        assertTrue(result is ApiResult.Failure)
        assertEquals("Unexpected response from server.", (result as ApiResult.Failure).error.message)
    }

    @Test
    fun `logout clears the session even if the network call fails`() = runTest {
        sessionManager.onLoggedIn("token-abc")
        val mutation = LogoutMutation("token-abc")
        val call = mockk<ApolloCall<LogoutMutation.Data>>()
        every { apolloClient.mutation(mutation) } returns call
        coEvery { call.execute() } throws RuntimeException("boom")

        repository.logout()

        assertFalse(sessionManager.isLoggedIn)
    }

    @Test
    fun `logout is a no-op when there is no active session`() = runTest {
        repository.logout()

        assertFalse(sessionManager.isLoggedIn)
    }
}
