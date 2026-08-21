package com.example.ticketmarketplace.ui.eventdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.ticketmarketplace.R
import com.example.ticketmarketplace.data.model.EventDetail
import com.example.ticketmarketplace.data.model.TicketOption

@Composable
fun EventDetailScreen(
    viewModel: EventDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        when {
            uiState.isLoading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            uiState.errorMessage != null -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text(uiState.errorMessage ?: "", color = MaterialTheme.colorScheme.error) }

            uiState.event != null -> EventDetailContent(
                event = uiState.event!!,
                addingTicketId = uiState.addingTicketId,
                onAddClick = { ticket -> viewModel.addToCart(ticket) },
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun EventDetailContent(
    event: EventDetail,
    addingTicketId: String?,
    onAddClick: (TicketOption) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier) {
        item {
            AsyncImage(
                model = event.imageUrl,
                contentDescription = event.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            )
            Column(Modifier.padding(18.dp)) {
                Text(event.title, style = MaterialTheme.typography.headlineSmall)
                Text(event.venueName, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                stringResource(R.string.event_detail_choose_ticket),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        items(event.tickets, key = { it.id }) { ticket ->
            TicketRow(
                ticket = ticket,
                isAdding = addingTicketId == ticket.id,
                onAddClick = { onAddClick(ticket) }
            )
        }

        event.description?.let { description ->
            item {
                Text(
                    stringResource(R.string.event_detail_about),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TicketRow(
    ticket: TicketOption,
    isAdding: Boolean,
    onAddClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(ticket.label, style = MaterialTheme.typography.titleSmall)
            Text(
                if (ticket.quantityAvailable > 0)
                    stringResource(R.string.event_detail_price_left, ticket.price.formatted(), ticket.quantityAvailable)
                else
                    stringResource(R.string.event_detail_sold_out),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Button(
            onClick = onAddClick,
            enabled = ticket.quantityAvailable > 0 && !isAdding
        ) {
            if (isAdding) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.action_add))
            }
        }
    }
}
