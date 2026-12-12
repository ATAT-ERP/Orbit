package com.example.orbit.ui.accounting

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.dto.JournalLineDto
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.SectionTitle
import com.example.orbit.ui.common.formatAmount
import com.example.orbit.ui.common.formatDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun JournalEntryDetailScreen(viewModel: JournalEntryDetailViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    // Carga, error y detalle se reemplazan con un fundido corto
    AnimatedContent(
        targetState = uiState,
        modifier = Modifier.fillMaxSize(),
        contentKey = { it::class },
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
        label = "Detalle del asiento"
    ) { state ->
        when (state) {
            is JournalEntryDetailUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is JournalEntryDetailUiState.Error -> {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ErrorMessage(state.message)
                    Button(
                        onClick = { viewModel.retry() },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            is JournalEntryDetailUiState.Content -> DetailContent(state)
        }
    }
}

@Composable
private fun DetailContent(state: JournalEntryDetailUiState.Content) {
    val entry = state.entry
    val origin = AccountingLabels.source(entry.sourceType) +
            (entry.sourceId?.let { " · ID $it" } ?: "")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Asiento N.º ${entry.number}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = AccountingLabels.status(entry.status),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(text = entry.description, style = MaterialTheme.typography.bodyMedium)
                    FieldRows(
                        "Fecha contable" to formatDate(entry.accountingDate),
                        "Origen" to origin,
                        "Moneda" to entry.currency,
                        "Registrado" to formatDateTime(entry.createdAt)
                    )
                }
            }
        }

        item { SectionTitle("Movimientos contables", Modifier.padding(top = 4.dp)) }

        if (entry.lines.isEmpty()) {
            item {
                Text(
                    text = "Este asiento no tiene movimientos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(entry.lines, key = { it.id }) { line -> LineCard(line) }
        }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                FieldRows(
                    "Total Debe" to formatAmount(state.totalDebit),
                    "Total Haber" to formatAmount(state.totalCredit),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

// Movimiento del asiento: cuenta, concepto e importes en Debe y Haber
@Composable
private fun LineCard(line: JournalLineDto) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${line.accountCode} ${line.accountName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = line.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FieldRows(
                "Debe" to lineAmount(line.debit),
                "Haber" to lineAmount(line.credit)
            )
        }
    }
}

// Como en la web, el lado sin importe se muestra con un guion
private fun lineAmount(value: String): String {
    return if (value.toBigDecimal().signum() == 0) "—" else formatAmount(value)
}

private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

// Fecha y hora de registro en la zona horaria del celular
private fun formatDateTime(value: String): String {
    return OffsetDateTime.parse(value)
        .atZoneSameInstant(ZoneId.systemDefault())
        .format(dateTimeFormatter)
}