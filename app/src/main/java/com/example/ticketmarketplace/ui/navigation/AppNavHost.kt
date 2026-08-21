package com.example.ticketmarketplace.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ticketmarketplace.R
import com.example.ticketmarketplace.ui.cart.CartBadgeViewModel
import com.example.ticketmarketplace.ui.cart.CartScreen
import com.example.ticketmarketplace.ui.checkout.CheckoutScreen
import com.example.ticketmarketplace.ui.eventdetail.EventDetailScreen
import com.example.ticketmarketplace.ui.events.EventListScreen
import com.example.ticketmarketplace.ui.login.LoginScreen
import com.example.ticketmarketplace.ui.wallet.WalletScreen

// Screens with the bottom tab bar.
private val bottomNavRoutes = setOf(Screen.Events.route, Screen.Wallet.route)

// Screens with the cart icon in the top bar — skipped on Cart/Checkout since
// you're already there.
private val cartIconRoutes = setOf(Screen.Events.route, Screen.Wallet.route, Screen.EventDetail.route)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val cartBadgeViewModel: CartBadgeViewModel = hiltViewModel()
    val cartCount by cartBadgeViewModel.itemCount.collectAsState()

    Scaffold(
        topBar = {
            if (currentRoute in cartIconRoutes) {
                TopAppBar(
                    title = { },
                    actions = {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(contentColor = Color.White) {
                                        Text(
                                            cartCount.toString(),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            IconButton(onClick = { navController.navigate(Screen.Cart.route) }) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = stringResource(R.string.cart_content_description))
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (currentRoute in bottomNavRoutes) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Events.route,
                        onClick = {
                            navController.navigate(Screen.Events.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Event, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_events)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Screen.Wallet.route,
                        onClick = {
                            navController.navigate(Screen.Wallet.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_my_tickets)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Login.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onLoggedIn = {
                        navController.navigate(Screen.Events.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Events.route) {
                EventListScreen(
                    onEventClick = { eventId ->
                        navController.navigate(Screen.EventDetail.createRoute(eventId))
                    }
                )
            }
            composable(
                route = Screen.EventDetail.route,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) {
                EventDetailScreen()
            }
            composable(Screen.Cart.route) {
                CartScreen(
                    onCheckoutClick = { navController.navigate(Screen.Checkout.route) }
                )
            }
            composable(Screen.Checkout.route) {
                CheckoutScreen(
                    onPaymentSuccess = {
                        navController.navigate(Screen.Wallet.route) {
                            popUpTo(Screen.Events.route)
                        }
                    }
                )
            }
            composable(Screen.Wallet.route) {
                WalletScreen()
            }
        }
    }
}
