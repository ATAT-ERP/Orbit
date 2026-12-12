package com.example.orbit.ui.accounting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.dto.AccountingRepository
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.JournalEntryDto
import com.example.orbit.dto.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

sealed interface JournalEntriesUiState {
    data object Loading : JournalEntriesUiState
    data class Content(val entries: List<JournalEntryDto>) : JournalEntriesUiState
    data object Empty : JournalEntriesUiState
    data class Error(val message: String) : JournalEntriesUiState
}

class JournalEntriesViewModel(private val accountingRepository: AccountingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<JournalEntriesUiState>(JournalEntriesUiState.Loading)
    val uiState: StateFlow<JournalEntriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                load(company.id)
            }
        }
    }

    fun retry() {
        val companyId = ActiveCompany.current.value?.id ?: return
        load(companyId)
    }

    private fun load(companyId: String) {
        _uiState.value = JournalEntriesUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = accountingRepository.getJournalEntries(companyId)) {
                is NetworkResult.Success -> if (result.data.isEmpty()) {
                    JournalEntriesUiState.Empty
                } else {
                    // NexusBack los ordena por fecha y número ascendentes; se muestra primero el más reciente
                    JournalEntriesUiState.Content(result.data.reversed())
                }
                is NetworkResult.Error -> JournalEntriesUiState.Error(
                    if (result.httpCode == 403) {
                        "No tenés permiso para consultar los asientos de esta compañía."
                    } else {
                        "No se pudieron cargar los asientos. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> JournalEntriesUiState.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }
}