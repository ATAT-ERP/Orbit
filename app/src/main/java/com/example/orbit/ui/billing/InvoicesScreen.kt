package com.example.orbit.ui.billing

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
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.ui.common.DateRangeFields
import com.example.orbit.ui.common.FilterActions
import com.example.orbit.ui.common.FiltersPanel
import com.example.orbit.ui.common.IconBadge
import com.example.orbit.ui.common.OptionSelector
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.formatAmount
import com.example.orbit.ui.common.stateMessageItem

@Composable
fun InvoicesScreen(
    viewModel: InvoicesViewModel,
    onOpenDetail: (BillingDocumentKind, Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Consultá las facturas y notas de crédito de la compañía activa.",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Filtros y resultados en la misma lista, así los filtros se desplazan junto con los comprobantes
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filters") {
                InvoiceFilters(
                    state = uiState,
                    onKindChange = viewModel::selectKind,
                    onFiltersChange = viewModel::updateFilters,
                    onSearch = viewModel::search,
                    onClear = viewModel::clearFilters
                )
            }
            when (val result = uiState.result) {
                is InvoicesResult.Loading -> stateMessageItem("Cargando comprobantes...", showProgress = true)
                is InvoicesResult.Empty -> stateMessageItem("No se encontraron comprobantes.")
                is InvoicesResult.Error -> errorItem(result.message, viewModel::retry)
                is InvoicesResult.Content -> items(result.rows, key = { "${it.kind}-${it.id}" }) { row ->
                    DocumentRow(row) { onOpenDetail(row.kind, row.id) }
                }
            }
        }
    }
}

@Composable
private fun InvoiceFilters(
    state: InvoicesUiState,
    onKindChange: (BillingDocumentKind?) -> Unit,
    onFiltersChange: ((BillingFilters) -> BillingFilters) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    val filters = state.filters
    val isInvoice = filters.kind == BillingDocumentKind.INVOICE

    FiltersPanel(activeCount = filters.activeCount) {
        OptionSelector(
            label = "Tipo de documento",
            options = BillingDocumentKind.entries,
            selected = filters.kind,
            optionLabel = ::kindLabel,
            onSelect = { onKindChange(it) },
            onClear = { onKindChange(null) }
        )
        OutlinedTextField(
            value = filters.receiver,
            onValueChange = { text -> onFiltersChange { it.copy(receiver = text) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Receptor") },
            placeholder = { Text("Nombre o documento") },
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )
        OutlinedTextField(
            value = filters.number,
            onValueChange = { text -> onFiltersChange { it.copy(number = text) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Número") },
            placeholder = { Text(if (isInvoice) "00001-00000015" else "Correlativo") },
            isError = state.numberError != null,
            supportingText = if (state.numberError != null) {
                { Text(state.numberError) }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )
        OptionSelector(
            label = "Estado",
            options = BillingLabels.statusValues,
            selected = filters.status,
            optionLabel = BillingLabels::status,
            onSelect = { status -> onFiltersChange { it.copy(status = status) } },
            onClear = { onFiltersChange { it.copy(status = null) } }
        )
        OptionSelector(
            label = "Tipo de comprobante",
            options = when (filters.kind) {
                BillingDocumentKind.INVOICE -> BillingLabels.invoiceTypeValues
                BillingDocumentKind.CREDIT_NOTE -> BillingLabels.creditNoteTypeValues
                null -> BillingLabels.invoiceTypeValues + BillingLabels.creditNoteTypeValues
            },
            selected = filters.type,
            optionLabel = BillingLabels::voucherType,
            onSelect = { type -> onFiltersChange { it.copy(type = type) } },
            onClear = { onFiltersChange { it.copy(type = null) } }
        )
        // El punto de venta solo filtra facturas, como en la web
        if (isInvoice) {
            OptionSelector(
                label = "Punto de venta",
                options = state.pointsOfSale,
                selected = state.pointsOfSale.find { it.id == filters.pointOfSaleId },
                optionLabel = { it.number },
                onSelect = { point -> onFiltersChange { it.copy(pointOfSaleId = point.id) } },
                onClear = { onFiltersChange { it.copy(pointOfSaleId = null) } }
            )
        }
        DateRangeFields(
            dateFrom = filters.dateFrom,
            dateTo = filters.dateTo,
            onDateFromChange = { date -> onFiltersChange { it.copy(dateFrom = date) } },
            onDateToChange = { date -> onFiltersChange { it.copy(dateTo = date) } }
        )
        Text(
            text = if (state.filtersChanged) {
                "Seleccioná Buscar para aplicar los filtros."
            } else {
                "Los filtros de fecha usan la fecha de emisión."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FilterActions(
            onSearch = onSearch,
            onClear = onClear,
            enabled = state.result !is InvoicesResult.Loading
        )
    }
}

private fun kindLabel(kind: BillingDocumentKind): String = when (kind) {
    BillingDocumentKind.INVOICE -> "Facturas"
    BillingDocumentKind.CREDIT_NOTE -> "Notas de crédito"
}

// Comprobante de la lista: tipo, número, fecha y receptor, con el total y el estado a la derecha
@Composable
private fun DocumentRow(row: BillingDocumentRow, onClick: () -> Unit) {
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
            IconBadge(Icons.Outlined.Receipt)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.type,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = row.number,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${BillingLabels.date(row.issueDate)} · ${row.receiverName ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatAmount(row.total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = BillingLabels.status(row.status),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}