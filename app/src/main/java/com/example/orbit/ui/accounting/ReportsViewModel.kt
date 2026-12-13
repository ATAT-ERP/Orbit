package com.example.orbit.ui.accounting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.dto.AccountDto
import com.example.orbit.dto.AccountingRepository
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.GeneralLedgerRowDto
import com.example.orbit.dto.JournalEntryDetailDto
import com.example.orbit.dto.NetworkResult
import com.example.orbit.dto.TrialBalanceRowDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class ReportType(val label: String) {
    DAILY_JOURNAL("Libro Diario"),
    GENERAL_LEDGER("Libro Mayor"),
    TRIAL_BALANCE("Sumas y Saldos")
}

// Plan de cuentas para elegir la cuenta del Libro Mayor; se pide recién al abrir esa pestaña
sealed interface AccountsState {
    data object NotLoaded : AccountsState
    data object Loading : AccountsState
    data class Content(val accounts: List<AccountDto>) : AccountsState
    data class Error(val message: String) : AccountsState
}

data class DailyJournalEntry(
    val entry: JournalEntryDetailDto,
    val totalDebit: String,
    val totalCredit: String
)

sealed interface ReportResult {
    data object Loading : ReportResult
    data object AwaitingAccount : ReportResult
    data class DailyJournal(val entries: List<DailyJournalEntry>) : ReportResult
    data class GeneralLedger(
        val account: AccountDto,
        val rows: List<GeneralLedgerRowDto>,
        val totalDebit: String,
        val totalCredit: String
    ) : ReportResult
    data class TrialBalance(val rows: List<TrialBalanceRowDto>) : ReportResult
    data class Error(val message: String) : ReportResult
}

data class ReportsUiState(
    val reportType: ReportType = ReportType.DAILY_JOURNAL,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
    val accounts: AccountsState = AccountsState.NotLoaded,
    val selectedAccount: AccountDto? = null,
    val result: ReportResult = ReportResult.Loading
)

class ReportsViewModel(private val accountingRepository: AccountingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    // Al pedir de nuevo se cancela el pedido anterior, para no mostrar un resultado viejo
    private var reportJob: Job? = null
    private var accountsJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _uiState.update { it.copy(accounts = AccountsState.NotLoaded, selectedAccount = null) }
                if (_uiState.value.reportType == ReportType.GENERAL_LEDGER) {
                    loadAccounts(company.id)
                }
                loadReport(company.id)
            }
        }
    }

    fun selectReport(type: ReportType) {
        if (type == _uiState.value.reportType) return
        _uiState.update { it.copy(reportType = type) }
        val companyId = ActiveCompany.current.value?.id ?: return
        if (type == ReportType.GENERAL_LEDGER && _uiState.value.accounts !is AccountsState.Content) {
            loadAccounts(companyId)
        }
        loadReport(companyId)
    }

    // Como en la web, elegir la cuenta no consulta: el Libro Mayor se pide con Buscar
    fun selectAccount(account: AccountDto) {
        _uiState.update { it.copy(selectedAccount = account) }
    }

    fun setDateFrom(date: LocalDate?) {
        _uiState.update { it.copy(dateFrom = date) }
    }

    fun setDateTo(date: LocalDate?) {
        _uiState.update { it.copy(dateTo = date) }
    }

    fun search() {
        val companyId = ActiveCompany.current.value?.id ?: return
        loadReport(companyId)
    }

    fun clearFilters() {
        _uiState.update { it.copy(dateFrom = null, dateTo = null) }
        search()
    }

    fun retryAccounts() {
        val companyId = ActiveCompany.current.value?.id ?: return
        loadAccounts(companyId)
    }

    private fun loadAccounts(companyId: String) {
        accountsJob?.cancel()
        _uiState.update { it.copy(accounts = AccountsState.Loading) }
        accountsJob = viewModelScope.launch {
            val accounts = when (val result = accountingRepository.getAccounts(companyId)) {
                is NetworkResult.Success -> AccountsState.Content(result.data.sortedWith(accountCodeOrder))
                is NetworkResult.Error -> AccountsState.Error(
                    if (result.httpCode == 403) {
                        "No tenés permiso para consultar las cuentas de esta compañía."
                    } else {
                        "No se pudieron cargar las cuentas. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> AccountsState.Error(CONNECTION_ERROR)
            }
            _uiState.update { it.copy(accounts = accounts) }
        }
    }

    private fun loadReport(companyId: String) {
        reportJob?.cancel()
        val state = _uiState.value
        val account = state.selectedAccount
        if (state.reportType == ReportType.GENERAL_LEDGER && account == null) {
            _uiState.update { it.copy(result = ReportResult.AwaitingAccount) }
            return
        }
        _uiState.update { it.copy(result = ReportResult.Loading) }
        val dateFrom = state.dateFrom?.toString()
        val dateTo = state.dateTo?.toString()
        reportJob = viewModelScope.launch {
            val result = when (state.reportType) {
                ReportType.DAILY_JOURNAL ->
                    accountingRepository.getDailyJournal(companyId, dateFrom, dateTo).toResult { entries ->
                        ReportResult.DailyJournal(
                            entries.map { entry ->
                                DailyJournalEntry(
                                    entry = entry,
                                    totalDebit = sum(entry.lines.map { it.debit }),
                                    totalCredit = sum(entry.lines.map { it.credit })
                                )
                            }
                        )
                    }
                ReportType.GENERAL_LEDGER -> {
                    // La cuenta ya se validó al inicio: sin cuenta no se llega a consultar
                    val ledgerAccount = requireNotNull(account)
                    accountingRepository.getGeneralLedger(companyId, ledgerAccount.id, dateFrom, dateTo).toResult { rows ->
                        ReportResult.GeneralLedger(
                            account = ledgerAccount,
                            rows = rows,
                            totalDebit = sum(rows.map { it.debit }),
                            totalCredit = sum(rows.map { it.credit })
                        )
                    }
                }
                ReportType.TRIAL_BALANCE ->
                    accountingRepository.getTrialBalance(companyId, dateFrom, dateTo).toResult { rows ->
                        ReportResult.TrialBalance(rows)
                    }
            }
            _uiState.update { it.copy(result = result) }
        }
    }

    // Errores con los mismos textos de la web
    private fun <T> NetworkResult<T>.toResult(content: (T) -> ReportResult): ReportResult {
        return when (this) {
            is NetworkResult.Success -> content(data)
            is NetworkResult.Error -> ReportResult.Error(
                when (httpCode) {
                    400 -> "Revisá las fechas ingresadas e intentá nuevamente."
                    403 -> "No tenés permiso para consultar los reportes de esta compañía."
                    404 -> "La cuenta seleccionada ya no existe. Elegí otra cuenta."
                    else -> "No se pudo cargar el reporte. Intentá nuevamente."
                }
            )
            is NetworkResult.Exception -> ReportResult.Error(CONNECTION_ERROR)
        }
    }

    private companion object {
        const val CONNECTION_ERROR = "No se pudo conectar. Revisá tu conexión e intentá de nuevo."

        // Totales del período solo para mostrar; los saldos los calcula NexusBack
        fun sum(amounts: List<String>): String = amounts.sumOf { it.toBigDecimal() }.toPlainString()

        // Orden por código con sus partes numéricas: 1.2 antes que 1.10, como en la web
        val accountCodeOrder = Comparator<AccountDto> { first, second ->
            val a = first.code.split(".")
            val b = second.code.split(".")
            a.zip(b).map { (x, y) ->
                val nx = x.toIntOrNull()
                val ny = y.toIntOrNull()
                if (nx != null && ny != null) nx.compareTo(ny) else x.compareTo(y)
            }.firstOrNull { it != 0 } ?: a.size.compareTo(b.size)
        }
    }
}