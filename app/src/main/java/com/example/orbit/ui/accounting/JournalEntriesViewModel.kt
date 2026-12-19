package com.example.orbit.ui.accounting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.JournalEntryDto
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
import java.time.LocalDate

data class JournalEntryFilters(
    val sourceType: String? = null,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null
) {
    val activeCount: Int
        get() = listOf(sourceType != null, dateFrom != null, dateTo != null).count { it }
}

sealed interface JournalEntriesResult {
    data object Loading : JournalEntriesResult
    data class Content(val entries: List<JournalEntryDto>) : JournalEntriesResult
    // filtered indica si la consulta se hizo con filtros, para elegir el mensaje
    data class Empty(val filtered: Boolean) : JournalEntriesResult
    data class Error(val message: String) : JournalEntriesResult
}

data class JournalEntriesUiState(
    // Pestaña elegida: null muestra publicados y revertidos
    val status: String? = null,
    val filters: JournalEntryFilters = JournalEntryFilters(),
    val result: JournalEntriesResult = JournalEntriesResult.Loading
)

class JournalEntriesViewModel(private val accountingRepository: AccountingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalEntriesUiState())
    val uiState: StateFlow<JournalEntriesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _uiState.value = JournalEntriesUiState()
                load(company.id)
            }
        }
    }

    fun retry() {
        val companyId = ActiveCompany.current.value?.id ?: return
        load(companyId)
    }

    // Cambiar de pestaña consulta enseguida con los filtros cargados
    fun selectStatus(status: String?) {
        _uiState.update { it.copy(status = status) }
        retry()
    }

    fun updateFilters(change: (JournalEntryFilters) -> JournalEntryFilters) {
        _uiState.update { it.copy(filters = change(it.filters)) }
    }

    fun search() = retry()

    fun clearFilters() {
        _uiState.update { it.copy(filters = JournalEntryFilters()) }
        retry()
    }

    private fun load(companyId: String) {
        loadJob?.cancel()
        val state = _uiState.value
        val filters = state.filters
        _uiState.update { it.copy(result = JournalEntriesResult.Loading) }
        loadJob = viewModelScope.launch {
            val result = accountingRepository.getJournalEntries(
                companyId = companyId,
                status = state.status,
                sourceType = filters.sourceType,
                dateFrom = filters.dateFrom?.toString(),
                dateTo = filters.dateTo?.toString()
            )
            val entriesResult = when (result) {
                is NetworkResult.Success -> if (result.data.isEmpty()) {
                    JournalEntriesResult.Empty(filtered = filters.activeCount > 0)
                } else {
                    // NexusBack los ordena por fecha y número ascendentes; se muestra primero el más reciente
                    JournalEntriesResult.Content(result.data.reversed())
                }
                is NetworkResult.Error -> JournalEntriesResult.Error(
                    when (result.httpCode) {
                        400 -> "Revisá las fechas ingresadas e intentá nuevamente."
                        403 -> "No tenés permiso para consultar los asientos de esta compañía."
                        else -> "No se pudieron cargar los asientos. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> JournalEntriesResult.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
            _uiState.update { it.copy(result = entriesResult) }
        }
    }
}