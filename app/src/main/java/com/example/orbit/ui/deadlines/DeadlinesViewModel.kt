package com.example.orbit.ui.deadlines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.DeadlineRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DeadlineFilters(
    val state: DeadlineState? = null,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null
) {
    val activeCount: Int
        get() = listOf(state != null, dateFrom != null, dateTo != null).count { it }
}

// Vencimientos agrupados por fecha
data class DeadlineDay(val date: String, val deadlines: List<DeadlineDto>)

sealed interface DeadlinesResult {
    data object Loading : DeadlinesResult
    data class Content(val days: List<DeadlineDay>) : DeadlinesResult
    // filtered: true si se buscó con filtros
    data class Empty(val filtered: Boolean) : DeadlinesResult
    data class Error(val message: String) : DeadlinesResult
}

data class DeadlinesUiState(
    val filters: DeadlineFilters = DeadlineFilters(),
    // Cantidad por estado, sin aplicar el filtro de estado
    val counts: Map<DeadlineState, Int> = emptyMap(),
    val result: DeadlinesResult = DeadlinesResult.Loading
)

class DeadlinesViewModel(private val deadlineRepository: DeadlineRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DeadlinesUiState())
    val uiState: StateFlow<DeadlinesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _uiState.value = DeadlinesUiState()
                load(company.id)
            }
        }
    }

    fun retry() {
        val companyId = ActiveCompany.current.value?.id ?: return
        load(companyId)
    }

    fun updateFilters(change: (DeadlineFilters) -> DeadlineFilters) {
        _uiState.update { it.copy(filters = change(it.filters)) }
    }

    fun search() = retry()

    fun clearFilters() {
        _uiState.update { it.copy(filters = DeadlineFilters()) }
        retry()
    }

    // Las fechas las filtra el backend y el estado se filtra acá
    private fun load(companyId: String) {
        loadJob?.cancel()
        val filters = _uiState.value.filters
        _uiState.update { it.copy(counts = emptyMap(), result = DeadlinesResult.Loading) }
        loadJob = viewModelScope.launch {
            val result = deadlineRepository.getDeadlines(
                companyId = companyId,
                dateFrom = filters.dateFrom?.toString(),
                dateTo = filters.dateTo?.toString()
            )
            _uiState.update { state ->
                when (result) {
                    is NetworkResult.Success -> {
                        val shown = result.data.filter { filters.state == null || it.state() == filters.state }
                        state.copy(
                            counts = result.data.groupingBy { it.state() }.eachCount(),
                            result = if (shown.isEmpty()) {
                                DeadlinesResult.Empty(filtered = filters.activeCount > 0)
                            } else {
                                DeadlinesResult.Content(
                                    shown.groupBy { it.dueDate }.map { (date, items) -> DeadlineDay(date, items) }
                                )
                            }
                        )
                    }
                    is NetworkResult.Error -> state.copy(
                        result = DeadlinesResult.Error(
                            if (result.httpCode == 400) {
                                "La fecha final debe ser igual o posterior a la inicial."
                            } else {
                                "No se pudieron cargar los vencimientos. Intentá nuevamente."
                            }
                        )
                    )
                    is NetworkResult.Exception -> state.copy(
                        result = DeadlinesResult.Error("No se pudo conectar. Revisá tu conexión e intentá de nuevo.")
                    )
                }
            }
        }
    }
}