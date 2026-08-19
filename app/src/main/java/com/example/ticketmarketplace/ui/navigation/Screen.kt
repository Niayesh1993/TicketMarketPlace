package com.example.ticketmarketplace.ui.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Events : Screen("events")
    data object Wallet : Screen("wallet")
    data object Cart : Screen("cart")
    data object Checkout : Screen("checkout")

    data object EventDetail : Screen("event/{eventId}") {
        fun createRoute(eventId: String) = "event/$eventId"
    }
}
