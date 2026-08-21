package com.example.ticketmarketplace.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ticketmarketplace.R
import com.example.ticketmarketplace.data.model.CartLineUi

@Composable
fun CartScreen(
    onCheckoutClick: () -> Unit,
    viewModel: CartViewModel = hiltViewModel()
) {
    val lines by viewModel.cartLines.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.cart_eyebrow),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(18.dp, 12.dp, 18.dp, 0.dp)
        )
        Text(stringResource(R.string.cart_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 18.dp))

        if (lines.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.cart_empty))
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(lines, key = { it.ticketId }) { line ->
                    CartLineRow(line = line, onRemove = { viewModel.removeLine(line.ticketId) })
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp))

            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.cart_total_label), style = MaterialTheme.typography.titleMedium)
                Text(viewModel.total.formatted(), style = MaterialTheme.typography.titleMedium)
            }

            Button(
                onClick = onCheckoutClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.cart_checkout_button, viewModel.total.formatted()))
            }
        }
    }
}

@Composable
private fun CartLineRow(line: CartLineUi, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                if (line.quantity > 1) stringResource(R.string.cart_line_quantity, line.ticketLabel, line.quantity) else line.ticketLabel,
                style = MaterialTheme.typography.titleSmall
            )
            Text(line.eventTitle, style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(line.price.formatted(), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRemove) { Text(stringResource(R.string.action_remove)) }
        }
    }
}
