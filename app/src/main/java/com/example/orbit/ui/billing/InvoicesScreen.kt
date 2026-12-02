package com.example.orbit.ui.billing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun InvoicesScreen(
    viewModel: InvoicesViewModel,
    onOpenDetail: (BillingDocumentKind, Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Comprobantes", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Consultá las facturas y notas de crédito de la compañía activa.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (val state = uiState) {
                    is InvoicesUiState.Loading -> {
                        CircularProgressIndicator()
                    }

                    is InvoicesUiState.Empty -> {
                        Text("No se encontraron comprobantes.")
                    }

                    is InvoicesUiState.Error -> {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { viewModel.retry() }) {
                                Text("Reintentar")
                            }
                        }
                    }

                    is InvoicesUiState.Content -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(state.rows, key = { "${it.kind}-${it.id}" }) { row ->
                                ListItem(
                                    overlineContent = { Text(row.type) },
                                    headlineContent = { Text(row.number) },
                                    supportingContent = {
                                        Text("${BillingLabels.date(row.issueDate)} · ${row.receiverName ?: "—"}")
                                    },
                                    trailingContent = {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(row.total)
                                            Text(
                                                text = BillingLabels.status(row.status),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenDetail(row.kind, row.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}