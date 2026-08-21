package com.example.ticketmarketplace.ui.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ticketmarketplace.R

@Composable
fun CheckoutScreen(
    onPaymentSuccess: () -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text(stringResource(R.string.checkout_eyebrow), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.checkout_title), style = MaterialTheme.typography.headlineSmall)

        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.checkout_total_due_label), style = MaterialTheme.typography.titleMedium)
            Text(viewModel.total.formatted(), style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = uiState.cardNumber,
            onValueChange = viewModel::onCardNumberChange,
            label = { Text(stringResource(R.string.checkout_card_number_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.checkout_save_card_label))
            Switch(checked = uiState.saveCard, onCheckedChange = viewModel::onSaveCardToggle)
        }

        uiState.errorMessage?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { viewModel.pay(onPaymentSuccess) },
            enabled = !uiState.isPaying,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isPaying) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.checkout_pay_button, viewModel.total.formatted()))
            }
        }
    }
}
