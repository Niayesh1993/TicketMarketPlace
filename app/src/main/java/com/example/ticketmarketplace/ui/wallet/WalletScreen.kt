package com.example.ticketmarketplace.ui.wallet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ticketmarketplace.R
import com.example.ticketmarketplace.data.model.WalletTicketUi
import com.example.ticketmarketplace.ui.components.BarcodeImage
import com.example.ticketmarketplace.ui.components.ErrorState
import com.example.ticketmarketplace.ui.components.TicketStubCard
import com.example.ticketmarketplace.ui.theme.Available

@Composable
fun WalletScreen(viewModel: WalletViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.wallet_eyebrow), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(18.dp, 12.dp, 18.dp, 0.dp))
        Text(stringResource(R.string.wallet_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 18.dp))

        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(error = uiState.error!!, onRetry = viewModel::load)
            }
            uiState.tickets.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.wallet_empty))
            }
            else -> LazyColumn {
                items(uiState.tickets, key = { it.id }) { ticket ->
                    WalletTicketRow(ticket)
                }
            }
        }
    }
}

@Composable
private fun WalletTicketRow(ticket: WalletTicketUi) {
    // OwnedTicket has no event reference in the schema, so this can only
    // show the ticket's own label/price/barcode, not which event it's for.
    TicketStubCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
        leftContent = {
            Column(Modifier.padding(12.dp)) {
                Text(ticket.label, style = MaterialTheme.typography.titleSmall)
                Text(ticket.price.formatted(), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                BarcodeImage(ticket.barcode, width = 180.dp, height = 44.dp)
                Text(
                    ticket.barcode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        rightContent = {
            Text(
                stringResource(R.string.wallet_ticket_valid),
                color = Available,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    )
}
