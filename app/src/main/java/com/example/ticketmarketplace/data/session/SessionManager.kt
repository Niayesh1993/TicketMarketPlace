package com.example.ticketmarketplace.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Access token lives in memory only — killing the app logs you out. Fine
 * for this POC; a real app would persist it securely and handle refresh.
 */
@Singleton
class SessionManager @Inject constructor() {

    private val _accessToken = MutableStateFlow<String?>(null)
    val accessToken: StateFlow<String?> = _accessToken.asStateFlow()

    val isLoggedIn: Boolean
        get() = _accessToken.value != null

    fun onLoggedIn(token: String) {
        _accessToken.value = token
    }

    fun onLoggedOut() {
        _accessToken.value = null
    }

    /** Every authenticated call needs this; fails loudly if called with no session. */
    fun requireAccessToken(): String =
        _accessToken.value ?: error("No active session — this call requires login")
}
