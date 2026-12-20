package com.example.orbit.ui.deadlines

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.ui.common.DateRangeFields
import com.example.orbit.ui.common.FilterActions
import com.example.orbit.ui.common.FiltersPanel
import com.example.orbit.ui.common.OptionSelector
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.stateMessageItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayLocale = Locale.forLanguageTag("es-AR")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", dayLocale)

@Composable
fun DeadlinesScreen(
    viewModel: DeadlinesViewModel,
    completed: Boolean,
    onCompletedHandled: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Al volver de completar una tarea se recarga con los mismos filtros
    LaunchedEffect(completed) {
        if (completed) {
            onCompletedHandled()
            viewModel.retry()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Consultá los vencimientos y tareas de la compañía activa.",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = viewModel::retry,
                enabled = uiState.result !is DeadlinesResult.Loading
            ) {
                Text("Actualizar")
            }
        }

        // Filtros, contadores y vencimientos en una sola lista
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filters") {
                DeadlineFiltersPanel(
                    state = uiState,
                    onFiltersChange = viewModel::updateFilters,
                    onSearch = viewModel::search,
                    onClear = viewModel::clearFilters
                )
            }
            when (val result = uiState.result) {
                is DeadlinesResult.Loading -> stateMessageItem("Cargando vencimientos...", showProgress = true)
                is DeadlinesResult.Error -> errorItem(result.message, viewModel::retry)
                is DeadlinesResult.Empty -> {
                    countersItem(uiState.counts)
                    stateMessageItem(
                        if (result.filtered) {
                            "No hay tareas que coincidan con los filtros."
                        } else {
                            "No hay vencimientos en esta compañía."
                        }
                    )
                }
                is DeadlinesResult.Content -> {
                    countersItem(uiState.counts)
                    result.days.forEach { day -> dayItems(day, onOpenDetail) }
                }
            }
        }
    }
}

@Composable
private fun DeadlineFiltersPanel(
    state: DeadlinesUiState,
    onFiltersChange: ((DeadlineFilters) -> DeadlineFilters) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    val filters = state.filters

    FiltersPanel(activeCount = filters.activeCount) {
        OptionSelector(
            label = "Estado",
            options = DeadlineState.entries,
            selected = filters.state,
            optionLabel = { it.pluralLabel },
            onSelect = { selected -> onFiltersChange { it.copy(state = selected) } },
            onClear = { onFiltersChange { it.copy(state = null) } }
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
            enabled = state.result !is DeadlinesResult.Loading
        )
    }
}

// Cantidad de vencimientos por estado
private fun LazyListScope.countersItem(counts: Map<DeadlineState, Int>) {
    item(key = "counters") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeadlineState.entries.forEach { state ->
                PanelCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = (counts[state] ?: 0).toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = state.colors().first
                        )
                        Text(
                            text = state.pluralLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// Fecha del día y sus vencimientos
private fun LazyListScope.dayItems(day: DeadlineDay, onOpenDetail: (String) -> Unit) {
    item(key = "day-${day.date}") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dayLabel(day.date),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${day.deadlines.size} ${if (day.deadlines.size == 1) "tarea" else "tareas"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    items(day.deadlines, key = { it.id }) { deadline ->
        DeadlineRow(deadline) { onOpenDetail(deadline.id) }
    }
}

// Tarjeta de un vencimiento
@Composable
private fun DeadlineRow(deadline: DeadlineDto, onClick: () -> Unit) {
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deadline.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!deadline.period.isNullOrBlank()) {
                    Text(
                        text = "Período: ${deadline.period}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DeadlineStateBadge(deadline.state())
        }
    }
}

// "2026-12-15" se muestra como "Martes, 15 de diciembre de 2026"
private fun dayLabel(date: String): String =
    LocalDate.parse(date).format(dayFormatter).replaceFirstChar { it.titlecase(dayLocale) }
