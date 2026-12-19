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

// Cuenta con las que dependen de ella según el código (1.1 depende de 1)
data class AccountNode(val account: AccountDto, val children: List<AccountNode>)

// Clasificación (Activo, Pasivo...) con sus cuentas de primer nivel
data class AccountGroup(val type: String, val roots: List<AccountNode>) {
    val total: Int get() = roots.sumOf { it.size() }
}

private fun AccountNode.size(): Int = 1 + children.sumOf { it.size() }

// Fila de la lista: una clasificación o una cuenta
sealed interface ChartRow {
    data class Classification(val type: String, val count: Int, val expanded: Boolean) : ChartRow

    // parents: cuentas superiores, de la más alta a la más cercana
    data class Account(
        val node: AccountNode,
        val parents: List<AccountDto>,
        val depth: Int,
        val expanded: Boolean
    ) : ChartRow
}

sealed interface ChartOfAccountsResult {
    data object Loading : ChartOfAccountsResult
    data class Content(val groups: List<AccountGroup>) : ChartOfAccountsResult {
        val total: Int get() = groups.sumOf { it.total }
    }
    data object Empty : ChartOfAccountsResult
    data class Error(val message: String) : ChartOfAccountsResult
}

data class ChartOfAccountsUiState(
    val query: String = "",
    // Una sola clasificación abierta a la vez
    val expandedType: String? = null,
    // Agrupaciones abiertas; la búsqueda no las cambia, así al limpiarla vuelve como estaba
    val expandedIds: Set<Int> = emptySet(),
    val selected: ChartRow.Account? = null,
    val result: ChartOfAccountsResult = ChartOfAccountsResult.Loading
) {
    val searching: Boolean get() = query.isNotBlank()

    // Sin búsqueda, el árbol con lo que está abierto; con búsqueda, las coincidencias con su ubicación
    val rows: List<ChartRow>
        get() {
            val groups = (result as? ChartOfAccountsResult.Content)?.groups.orEmpty()
            return if (searching) searchRows(groups) else treeRows(groups)
        }

    private fun treeRows(groups: List<AccountGroup>): List<ChartRow> = buildList {
        groups.forEach { group ->
            val expanded = group.type == expandedType
            add(ChartRow.Classification(group.type, group.total, expanded))
            if (expanded) group.roots.forEach { addNode(it, emptyList()) }
        }
    }

    private fun MutableList<ChartRow>.addNode(node: AccountNode, parents: List<AccountDto>) {
        val expanded = node.account.id in expandedIds
        add(ChartRow.Account(node, parents, parents.size, expanded))
        if (expanded) node.children.forEach { addNode(it, parents + node.account) }
    }

    private fun searchRows(groups: List<AccountGroup>): List<ChartRow> {
        val term = normalize(query.trim())
        return buildList {
            groups.forEach { group ->
                val matches = mutableListOf<ChartRow.Account>()
                fun visit(node: AccountNode, parents: List<AccountDto>) {
                    if (normalize("${node.account.code} ${node.account.name}").contains(term)) {
                        matches += ChartRow.Account(node, parents, depth = 0, expanded = false)
                    }
                    node.children.forEach { visit(it, parents + node.account) }
                }
                group.roots.forEach { visit(it, emptyList()) }
                if (matches.isNotEmpty()) {
                    add(ChartRow.Classification(group.type, matches.size, expanded = true))
                    addAll(matches)
                }
            }
        }
    }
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

    // Abrir una clasificación cierra la que estaba abierta
    fun toggleClassification(type: String) {
        _uiState.update { it.copy(expandedType = if (it.expandedType == type) null else type) }
    }

    fun toggleAccount(accountId: Int) {
        _uiState.update { state ->
            val ids = state.expandedIds
            state.copy(expandedIds = if (accountId in ids) ids - accountId else ids + accountId)
        }
    }

    fun openAccount(row: ChartRow.Account) {
        _uiState.update { it.copy(selected = row) }
    }

    fun closeAccount() {
        _uiState.update { it.copy(selected = null) }
    }

    private fun load(companyId: String) {
        loadJob?.cancel()
        _uiState.update { it.copy(result = ChartOfAccountsResult.Loading) }
        loadJob = viewModelScope.launch {
            val result = when (val response = accountingRepository.getAccounts(companyId)) {
                is NetworkResult.Success -> if (response.data.isEmpty()) {
                    ChartOfAccountsResult.Empty
                } else {
                    ChartOfAccountsResult.Content(buildGroups(response.data))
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

// Agrupa por el tipo que informa NexusBack (un tipo desconocido va al final) y arma el árbol de cada uno
private fun buildGroups(accounts: List<AccountDto>): List<AccountGroup> {
    val order = AccountingLabels.accountTypeValues
    return accounts
        .groupBy { it.accountType }
        .map { (type, list) -> AccountGroup(type, buildTree(list.sortedWith(accountCodeOrder))) }
        .sortedBy { group -> order.indexOf(group.type).takeIf { it >= 0 } ?: order.size }
}

// NexusBack no informa la cuenta padre: es la cuenta del mismo tipo con el código más largo
// que contiene al de esta por partes (1.1 para 1.1.01; si no existe, 1). Sin límite de niveles.
private fun buildTree(sorted: List<AccountDto>): List<AccountNode> {
    val byCode = sorted.associateBy { it.code }
    val children = mutableMapOf<String?, MutableList<AccountDto>>()
    sorted.forEach { account ->
        val parts = account.code.split(".")
        val parent = (parts.size - 1 downTo 1)
            .map { parts.take(it).joinToString(".") }
            .firstOrNull { it in byCode }
        children.getOrPut(parent) { mutableListOf() } += account
    }
    fun node(account: AccountDto): AccountNode =
        AccountNode(account, children[account.code].orEmpty().map(::node))
    return children[null].orEmpty().map(::node)
}

// Minúsculas y sin acentos, para buscar "credito" y encontrar "Crédito"
private fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
