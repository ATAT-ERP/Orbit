package com.example.orbit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.dto.AccountingRepository
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.BillingRepository
import com.example.orbit.dto.CompanyDto
import com.example.orbit.dto.JournalEntryDto
import com.example.orbit.dto.NetworkResult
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

class HomeViewModel(
    private val accountingRepository: AccountingRepository,
    private val billingRepository: BillingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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

    private suspend fun invoiceCount(companyId: String): Int? {
        val result = billingRepository.getInvoices(companyId)
        return if (result is NetworkResult.Success) result.data.size else null
    }

    private companion object {
        const val LATEST_ENTRIES = 5
    }
}