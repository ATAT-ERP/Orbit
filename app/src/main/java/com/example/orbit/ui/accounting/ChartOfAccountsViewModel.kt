package com.example.orbit.ui.accounting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.AccountDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.AccountingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer

// Cuentas de un mismo tipo (Activo, Pasivo...), ordenadas por código
data class AccountGroup(val type: String, val accounts: List<AccountDto>)

sealed interface ChartOfAccountsResult {
    data object Loading : ChartOfAccountsResult
    data class Content(val groups: List<AccountGroup>) : ChartOfAccountsResult {
        val total: Int get() = groups.sumOf { it.accounts.size }
    }
    data object Empty : ChartOfAccountsResult
    data class Error(val message: String) : ChartOfAccountsResult
}

data class ChartOfAccountsUiState(
    val query: String = "",
    // Grupos abiertos en el árbol; la búsqueda no los cambia, así al limpiarla vuelve como estaba
    val expandedTypes: Set<String> = emptySet(),
    val selectedAccount: AccountDto? = null,
    val result: ChartOfAccountsResult = ChartOfAccountsResult.Loading
) {
    val searching: Boolean get() = query.isNotBlank()

    // Con búsqueda quedan solo las cuentas que coinciden, dentro de su grupo
    val visibleGroups: List<AccountGroup>
        get() {
            val groups = (result as? ChartOfAccountsResult.Content)?.groups.orEmpty()
            if (!searching) return groups
            val term = normalize(query.trim())
            return groups
                .map { group ->
                    group.copy(accounts = group.accounts.filter { normalize("${it.code} ${it.name}").contains(term) })
                }
                .filter { it.accounts.isNotEmpty() }
        }

    // Mientras se busca se ven abiertos todos los grupos con resultados
    fun isExpanded(type: String): Boolean = searching || type in expandedTypes
}

class ChartOfAccountsViewModel(private val accountingRepository: AccountingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ChartOfAccountsUiState())
    val uiState: StateFlow<ChartOfAccountsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _uiState.value = ChartOfAccountsUiState()
                load(company.id)
            }
        }
    }

    fun retry() {
        val companyId = ActiveCompany.current.value?.id ?: return
        load(companyId)
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun toggleGroup(type: String) {
        _uiState.update { state ->
            val expanded = if (type in state.expandedTypes) state.expandedTypes - type else state.expandedTypes + type
            state.copy(expandedTypes = expanded)
        }
    }

    fun openAccount(account: AccountDto) {
        _uiState.update { it.copy(selectedAccount = account) }
    }

    fun closeAccount() {
        _uiState.update { it.copy(selectedAccount = null) }
    }

    private fun load(companyId: String) {
        loadJob?.cancel()
        _uiState.update { it.copy(result = ChartOfAccountsResult.Loading) }
        loadJob = viewModelScope.launch {
            val result = when (val response = accountingRepository.getAccounts(companyId)) {
                is NetworkResult.Success -> if (response.data.isEmpty()) {
                    ChartOfAccountsResult.Empty
                } else {
                    ChartOfAccountsResult.Content(groupByType(response.data))
                }
                is NetworkResult.Error -> ChartOfAccountsResult.Error(
                    if (response.httpCode == 403) {
                        "No tenés permiso para consultar el plan de cuentas de esta compañía."
                    } else {
                        "No se pudo cargar el plan de cuentas. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> ChartOfAccountsResult.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
            _uiState.update { it.copy(result = result) }
        }
    }
}

// Agrupa por el tipo que informa NexusBack; un tipo desconocido va al final
private fun groupByType(accounts: List<AccountDto>): List<AccountGroup> {
    val order = AccountingLabels.accountTypeValues
    return accounts
        .groupBy { it.accountType }
        .map { (type, list) -> AccountGroup(type, list.sortedWith(accountCodeOrder)) }
        .sortedBy { group -> order.indexOf(group.type).takeIf { it >= 0 } ?: order.size }
}

// Minúsculas y sin acentos, para buscar "credito" y encontrar "Crédito"
private fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")