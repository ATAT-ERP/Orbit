package com.example.orbit.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onLogout: () -> Unit,
    onChangeCompany: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenInvoices: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(text = "Panel de trabajo", style = MaterialTheme.typography.headlineSmall)
            }

            when (val state = uiState) {
                is HomeUiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is HomeUiState.Error -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.retry() }) {
                            Text("Reintentar")
                        }
                    }
                }

                is HomeUiState.Content -> {
                    item {
                        SummaryCard(
                            label = "Empresa activa",
                            value = state.companyName,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SummaryCard(
                                label = "Asientos",
                                value = state.journalEntryCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryCard(
                                label = "Comprobantes",
                                value = state.invoiceCount?.toString() ?: "No disponible",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Text(text = "Últimos movimientos", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.latestEntries.isEmpty()) {
                        item {
                            Text("Todavía no hay movimientos contables.")
                        }
                    } else {
                        items(state.latestEntries, key = { it.id }) { entry ->
                            ListItem(
                                headlineContent = { Text(entry.description) },
                                supportingContent = {
                                    Text("N° ${entry.number} · ${formatDate(entry.accountingDate)}")
                                },
                                trailingContent = { Text(statusLabel(entry.status)) }
                            )
                        }
                    }
                }
            }

            item {
                Text(text = "Accesos rápidos", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenCloud, modifier = Modifier.fillMaxWidth()) {
                        Text("Archivos")
                    }
                    OutlinedButton(onClick = onOpenInvoices, modifier = Modifier.fillMaxWidth()) {
                        Text("Comprobantes")
                    }
                    OutlinedButton(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
                        Text("Mi perfil")
                    }
                    OutlinedButton(onClick = onChangeCompany, modifier = Modifier.fillMaxWidth()) {
                        Text("Cambiar de empresa")
                    }
                }
            }
            item {
                TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(text = value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun formatDate(accountingDate: String): String {
    return LocalDate.parse(accountingDate).format(dateFormatter)
}

private fun statusLabel(status: String): String {
    return when (status) {
        "POSTED" -> "Publicado"
        "REVERSED" -> "Revertido"
        else -> status
    }
}