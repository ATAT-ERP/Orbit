package com.example.orbit.ui.accounting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orbit.dto.JournalEntryDto
import com.example.orbit.ui.common.DateRangeFields
import com.example.orbit.ui.common.FilterActions
import com.example.orbit.ui.common.FiltersPanel
import com.example.orbit.ui.common.IconBadge
import com.example.orbit.ui.common.OptionSelector
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.formatDate
import com.example.orbit.ui.common.stateMessageItem

// Pestañas de estado, como en la web; los borradores no forman parte del historial
private val statusTabs = listOf(
    null to "Todos",
    "POSTED" to "Publicados",
    "REVERSED" to "Revertidos"
)

@Composable
fun JournalEntriesScreen(
    viewModel: JournalEntriesViewModel,
    onOpenDetail: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Se muestran los asientos de la compañía activa en orden cronológico.",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        TabRow(selectedTabIndex = statusTabs.indexOfFirst { it.first == uiState.status }) {
            statusTabs.forEach { (status, label) ->
                Tab(
                    selected = status == uiState.status,
                    onClick = { viewModel.selectStatus(status) },
                    text = { Text(label) }
                )
            }
        }

        // Filtros y resultados en la misma lista, así los filtros se desplazan junto con los asientos
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filters") {
                EntryFilters(
                    state = uiState,
                    onFiltersChange = viewModel::updateFilters,
                    onSearch = viewModel::search,
                    onClear = viewModel::clearFilters
                )
            }
            when (val result = uiState.result) {
                is JournalEntriesResult.Loading -> stateMessageItem("Cargando asientos...", showProgress = true)
                is JournalEntriesResult.Empty -> stateMessageItem(emptyMessage(result.filtered, uiState.status))
                is JournalEntriesResult.Error -> errorItem(result.message, viewModel::retry)
                is JournalEntriesResult.Content -> {
                    item(key = "count") {
                        val count = result.entries.size
                        Text(
                            text = "$count ${if (count == 1) "resultado" else "resultados"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(result.entries, key = { it.id }) { entry ->
                        EntryRow(entry) { onOpenDetail(entry.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryFilters(
    state: JournalEntriesUiState,
    onFiltersChange: ((JournalEntryFilters) -> JournalEntryFilters) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    val filters = state.filters

    FiltersPanel(activeCount = filters.activeCount) {
        OptionSelector(
            label = "Origen",
            options = AccountingLabels.sourceValues,
            selected = filters.sourceType,
            optionLabel = AccountingLabels::source,
            onSelect = { source -> onFiltersChange { it.copy(sourceType = source) } },
            onClear = { onFiltersChange { it.copy(sourceType = null) } }
        )
        DateRangeFields(
            dateFrom = filters.dateFrom,
            dateTo = filters.dateTo,
            onDateFromChange = { date -> onFiltersChange { it.copy(dateFrom = date) } },
            onDateToChange = { date -> onFiltersChange { it.copy(dateTo = date) } }
        )
        FilterActions(
            onSearch = onSearch,
            onClear = onClear,
            enabled = state.result !is JournalEntriesResult.Loading
        )
    }
}

// Mensajes de la web: con filtros uno general, sin filtros según la pestaña
private fun emptyMessage(filtered: Boolean, status: String?): String = when {
    filtered -> "No se encontraron asientos con esos filtros."
    status == "POSTED" -> "No hay asientos publicados en esta compañía."
    status == "REVERSED" -> "No hay asientos revertidos en esta compañía."
    else -> "Todavía no hay asientos en esta compañía."
}

// Asiento de la lista: número, fecha y descripción, con el estado a la derecha
@Composable
private fun EntryRow(entry: JournalEntryDto, onClick: () -> Unit) {
    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(Icons.Outlined.Description)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Asiento N.º ${entry.number}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatDate(entry.accountingDate),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = AccountingLabels.status(entry.status),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}