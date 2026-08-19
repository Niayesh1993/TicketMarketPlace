package com.example.ticketmarketplace.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the current session's access token in memory only.
 *
 * Deliberate simplification for this POC: the token is not persisted to
 * disk, so the user is logged out whenever the process dies. A production
 * app would persist this in EncryptedSharedPreferences (or the DataStore
 * equivalent) and would also handle token refresh/expiry — neither of
 * which this backend's schema exposes anyway.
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
