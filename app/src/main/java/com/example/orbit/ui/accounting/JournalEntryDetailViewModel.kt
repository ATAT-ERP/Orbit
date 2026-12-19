package com.example.orbit.ui.accounting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.JournalEntryDetailDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.AccountingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface JournalEntryDetailUiState {
    data object Loading : JournalEntryDetailUiState
    data class Content(
        val entry: JournalEntryDetailDto,
        val totalDebit: String,
        val totalCredit: String
    ) : JournalEntryDetailUiState
    data class Error(val message: String) : JournalEntryDetailUiState
}

class JournalEntryDetailViewModel(
    private val accountingRepository: AccountingRepository,
    private val entryId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow<JournalEntryDetailUiState>(JournalEntryDetailUiState.Loading)
    val uiState: StateFlow<JournalEntryDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        val companyId = ActiveCompany.current.value?.id ?: return
        _uiState.value = JournalEntryDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = accountingRepository.getJournalEntry(companyId, entryId)) {
                is NetworkResult.Success -> {
                    // Totales solo para mostrar; no se valida ni se calcula nada contable
                    val lines = result.data.lines
                    JournalEntryDetailUiState.Content(
                        entry = result.data,
                        totalDebit = lines.sumOf { it.debit.toBigDecimal() }.toPlainString(),
                        totalCredit = lines.sumOf { it.credit.toBigDecimal() }.toPlainString()
                    )
                }
                is NetworkResult.Error -> JournalEntryDetailUiState.Error(
                    when (result.httpCode) {
                        403 -> "No tenés permiso para consultar los asientos de esta compañía."
                        404 -> "El asiento ya no está disponible. Actualizá el listado."
                        else -> "No se pudo cargar el detalle. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> JournalEntryDetailUiState.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }
}