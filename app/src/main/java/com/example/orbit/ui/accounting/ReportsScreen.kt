package com.example.orbit.ui.accounting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.orbit.dto.AccountDto
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.formatDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
            AccountSelector(
                accounts = state.accounts,
                selected = state.selectedAccount,
                onSelect = onSelectAccount
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = "Desde",
                date = state.dateFrom,
                onDateChange = onDateFromChange,
                modifier = Modifier.weight(1f)
            )
            DateField(
                label = "Hasta",
                date = state.dateTo,
                onDateChange = onDateToChange,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onSearch,
                enabled = !isLoading,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text("Buscar", modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedButton(
                onClick = onClear,
                enabled = !isLoading,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Limpiar filtros")
            }
        }
    }
}

// Cuentas ordenadas por código; el selector se habilita cuando ya están cargadas
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSelector(
    accounts: AccountsState,
    selected: AccountDto?,
    onSelect: (AccountDto) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = (accounts as? AccountsState.Content)?.accounts.orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it && options.isNotEmpty() }
    ) {
        OutlinedTextField(
            value = selected?.let(::accountLabel).orEmpty(),
            onValueChange = {},
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            readOnly = true,
            enabled = options.isNotEmpty(),
            label = { Text("Cuenta") },
            placeholder = { Text("Seleccioná una cuenta") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { account ->
                DropdownMenuItem(
                    text = { Text(accountLabel(account)) },
                    onClick = {
                        onSelect(account)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun accountLabel(account: AccountDto): String = "${account.code} · ${account.name}"

// Campo de fecha de solo lectura: al tocarlo se abre el calendario de Material 3
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = date?.let { formatDate(it.toString()) }.orEmpty(),
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )
        // Capa encima del campo para que el toque abra el calendario en vez del teclado
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true }
        )
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date?.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateChange(pickerState.selectedDateMillis?.toUtcDate())
                        showPicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

// El DatePicker trabaja con milisegundos a medianoche UTC
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun LazyListScope.reportResultItems(
    state: ReportsUiState,
    onRetry: () -> Unit,
    onRetryAccounts: () -> Unit
) {
    when (val result = state.result) {
        is ReportResult.Loading -> stateMessage("Cargando reporte...", showProgress = true)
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
        is AccountsState.Loading -> stateMessage("Cargando cuentas...", showProgress = true)
        is AccountsState.Error -> errorItem(accounts.message, onRetryAccounts)
        is AccountsState.Content -> stateMessage(
            when {
                accounts.accounts.isEmpty() -> "No hay cuentas disponibles para consultar el Libro Mayor."
                state.selectedAccount == null -> "Seleccioná una cuenta y luego Buscar para consultar su Libro Mayor."
                else -> "Presioná Buscar para consultar el Libro Mayor de la cuenta seleccionada."
            }
        )
    }
}

private fun LazyListScope.stateMessage(message: String, showProgress: Boolean = false) {
    item(key = "report_state") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun LazyListScope.errorItem(message: String, onRetry: () -> Unit) {
    item(key = "report_error") {
        Column(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ErrorMessage(message)
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Reintentar")
            }
        }
    }
}