package com.example.orbit.ui.accounting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.AccountDto
import com.example.orbit.ui.common.DateRangeFields
import com.example.orbit.ui.common.FilterActions
import com.example.orbit.ui.common.OptionSelector
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.stateMessageItem
import java.time.LocalDate

@Composable
fun ReportsScreen(viewModel: ReportsViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Consultá el Libro Diario, el Libro Mayor y el balance de Sumas y Saldos de la compañía activa.",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Pestañas con el ancho de su texto: en pantallas angostas "Sumas y Saldos" no se corta en dos líneas
        ScrollableTabRow(
            selectedTabIndex = uiState.reportType.ordinal,
            edgePadding = 16.dp
        ) {
            ReportType.entries.forEach { type ->
                Tab(
                    selected = type == uiState.reportType,
                    onClick = { viewModel.selectReport(type) },
                    text = { Text(type.label) }
                )
            }
        }

        // Filtros y resultados van en la misma lista, así los filtros se desplazan junto con los datos
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filters") {
                ReportFilters(
                    state = uiState,
                    onSelectAccount = viewModel::selectAccount,
                    onDateFromChange = viewModel::setDateFrom,
                    onDateToChange = viewModel::setDateTo,
                    onSearch = viewModel::search,
                    onClear = viewModel::clearFilters
                )
            }
            reportResultItems(
                state = uiState,
                onRetry = viewModel::search,
                onRetryAccounts = viewModel::retryAccounts
            )
        }
    }
}

@Composable
private fun ReportFilters(
    state: ReportsUiState,
    onSelectAccount: (AccountDto) -> Unit,
    onDateFromChange: (LocalDate?) -> Unit,
    onDateToChange: (LocalDate?) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    val isLoading = state.result is ReportResult.Loading

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.reportType == ReportType.GENERAL_LEDGER) {
            // Cuentas ordenadas por código; el selector se habilita cuando ya están cargadas
            OptionSelector(
                label = "Cuenta",
                options = (state.accounts as? AccountsState.Content)?.accounts.orEmpty(),
                selected = state.selectedAccount,
                optionLabel = ::accountLabel,
                onSelect = onSelectAccount,
                placeholder = "Seleccioná una cuenta"
            )
        }
        DateRangeFields(
            dateFrom = state.dateFrom,
            dateTo = state.dateTo,
            onDateFromChange = onDateFromChange,
            onDateToChange = onDateToChange
        )
        FilterActions(onSearch = onSearch, onClear = onClear, enabled = !isLoading)
    }
}

private fun accountLabel(account: AccountDto): String = "${account.code} · ${account.name}"

private fun LazyListScope.reportResultItems(
    state: ReportsUiState,
    onRetry: () -> Unit,
    onRetryAccounts: () -> Unit
) {
    when (val result = state.result) {
        is ReportResult.Loading -> stateMessageItem("Cargando reporte...", showProgress = true)
        is ReportResult.AwaitingAccount -> awaitingAccountItems(state, onRetryAccounts)
        is ReportResult.DailyJournal -> dailyJournalItems(result.entries)
        is ReportResult.GeneralLedger -> generalLedgerItems(result)
        is ReportResult.TrialBalance -> trialBalanceItems(result.rows)
        is ReportResult.Error -> errorItem(result.message, onRetry)
    }
}

// Libro Mayor sin consultar: estado de las cuentas o qué falta para poder buscar
private fun LazyListScope.awaitingAccountItems(state: ReportsUiState, onRetryAccounts: () -> Unit) {
    when (val accounts = state.accounts) {
        is AccountsState.NotLoaded,
        is AccountsState.Loading -> stateMessageItem("Cargando cuentas...", showProgress = true)
        is AccountsState.Error -> errorItem(accounts.message, onRetryAccounts)
        is AccountsState.Content -> stateMessageItem(
            when {
                accounts.accounts.isEmpty() -> "No hay cuentas disponibles para consultar el Libro Mayor."
                state.selectedAccount == null -> "Seleccioná una cuenta y luego Buscar para consultar su Libro Mayor."
                else -> "Presioná Buscar para consultar el Libro Mayor de la cuenta seleccionada."
            }
        )
    }
}