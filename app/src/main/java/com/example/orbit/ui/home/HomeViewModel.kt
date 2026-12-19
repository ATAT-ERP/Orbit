package com.example.orbit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.JournalEntryDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.AccountingRepository
import com.example.orbit.data.repository.BillingRepository
import com.example.orbit.data.repository.DeadlineRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(
        val companyName: String,
        val journalEntryCount: Int,
        val invoiceCount: Int?,
        val latestEntries: List<JournalEntryDto>
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

// Resumen de vencimientos, como el "Pulso de gestión" de la web
data class DeadlinesSummary(
    val overdue: Int,
    val pending: Int,
    val upcoming: Int,
    val next: List<DeadlineDto>
)

// Estado propio: si fallan los vencimientos, el resto del inicio se sigue viendo
sealed interface HomeDeadlinesState {
    data object Loading : HomeDeadlinesState
    data class Content(val summary: DeadlinesSummary) : HomeDeadlinesState
    data class Error(val message: String) : HomeDeadlinesState
}

class HomeViewModel(
    private val accountingRepository: AccountingRepository,
    private val billingRepository: BillingRepository,
    private val deadlineRepository: DeadlineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _deadlinesState = MutableStateFlow<HomeDeadlinesState>(HomeDeadlinesState.Loading)
    val deadlinesState: StateFlow<HomeDeadlinesState> = _deadlinesState.asStateFlow()

    private var deadlinesJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                loadSummary(company)
            }
        }
    }

    fun retry() {
        val company = ActiveCompany.current.value ?: return
        loadSummary(company)
    }

    private fun loadSummary(company: CompanyDto) {
        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val entries = accountingRepository.getJournalEntries(company.id)) {
                is NetworkResult.Success -> HomeUiState.Content(
                    companyName = company.name,
                    journalEntryCount = entries.data.size,
                    invoiceCount = invoiceCount(company.id),
                    latestEntries = entries.data.takeLast(LATEST_ENTRIES).reversed()
                )
                is NetworkResult.Error -> HomeUiState.Error("No se pudo cargar el resumen contable.")
                is NetworkResult.Exception -> HomeUiState.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }

    // Se llama cada vez que se muestra el inicio: al volver, un vencimiento pudo haberse completado.
    // Si ya hay datos se dejan a la vista mientras se actualizan.
    fun refreshDeadlines() {
        val company = ActiveCompany.current.value ?: return
        deadlinesJob?.cancel()
        if (_deadlinesState.value !is HomeDeadlinesState.Content) {
            _deadlinesState.value = HomeDeadlinesState.Loading
        }
        deadlinesJob = viewModelScope.launch {
            _deadlinesState.value = when (val result = deadlineRepository.getDeadlines(company.id)) {
                is NetworkResult.Success -> HomeDeadlinesState.Content(summarize(result.data))
                is NetworkResult.Error -> HomeDeadlinesState.Error("No se pudieron cargar los vencimientos.")
                is NetworkResult.Exception -> HomeDeadlinesState.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }

    // La lista viene completa y ordenada por fecha: los primeros pendientes son los atrasados y los más cercanos
    private fun summarize(deadlines: List<DeadlineDto>): DeadlinesSummary {
        val pending = deadlines.filter { it.status == "pending" }
        return DeadlinesSummary(
            overdue = pending.count { it.overdue },
            pending = pending.size,
            upcoming = pending.count { it.dueSoon },
            next = pending.take(NEXT_DEADLINES)
        )
    }

    private suspend fun invoiceCount(companyId: String): Int? {
        val result = billingRepository.getInvoices(companyId)
        return if (result is NetworkResult.Success) result.data.size else null
    }

    private companion object {
        const val LATEST_ENTRIES = 5
        const val NEXT_DEADLINES = 3
    }
}