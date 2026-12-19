package com.example.orbit.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.CreditNoteItemDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.BillingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface InvoiceDetailUiState {
    data object Loading : InvoiceDetailUiState
    data class InvoiceContent(val invoice: InvoiceDto) : InvoiceDetailUiState
    data class CreditNoteContent(
        val creditNote: CreditNoteDto,
        val items: List<CreditNoteItemDto>,
        val pointOfSaleNumber: String
    ) : InvoiceDetailUiState
    data class Error(val message: String) : InvoiceDetailUiState
}

class InvoiceDetailViewModel(
    private val billingRepository: BillingRepository,
    private val kind: BillingDocumentKind,
    private val documentId: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow<InvoiceDetailUiState>(InvoiceDetailUiState.Loading)
    val uiState: StateFlow<InvoiceDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        val companyId = ActiveCompany.current.value?.id ?: return
        _uiState.value = InvoiceDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (kind) {
                BillingDocumentKind.INVOICE -> loadInvoice(companyId)
                BillingDocumentKind.CREDIT_NOTE -> loadCreditNote(companyId)
            }
        }
    }

    private suspend fun loadInvoice(companyId: String): InvoiceDetailUiState {
        val invoice = billingRepository.getInvoice(companyId, documentId)
        if (invoice !is NetworkResult.Success) {
            return InvoiceDetailUiState.Error(errorMessage(invoice))
        }
        return InvoiceDetailUiState.InvoiceContent(invoice.data)
    }

    private suspend fun loadCreditNote(companyId: String): InvoiceDetailUiState {
        val creditNote = billingRepository.getCreditNote(companyId, documentId)
        val items = billingRepository.getCreditNoteItems(companyId, documentId)
        if (creditNote !is NetworkResult.Success) {
            return InvoiceDetailUiState.Error(errorMessage(creditNote))
        }
        if (items !is NetworkResult.Success) {
            return InvoiceDetailUiState.Error(errorMessage(items))
        }

        val pointOfSale = creditNote.data.pointOfSale
        val points = billingRepository.getPointsOfSale(companyId)
        val pointNumber = if (points is NetworkResult.Success) {
            points.data.find { it.id == pointOfSale }?.number
        } else {
            null
        }
        return InvoiceDetailUiState.CreditNoteContent(
            creditNote = creditNote.data,
            items = items.data,
            pointOfSaleNumber = pointNumber ?: "ID $pointOfSale"
        )
    }

    private fun errorMessage(result: NetworkResult<*>): String {
        return when (result) {
            is NetworkResult.Error -> when (result.httpCode) {
                403 -> "No tenés permiso para consultar los datos de esta compañía."
                404 -> "No se encontró el recurso solicitado."
                else -> "No se pudo cargar el detalle. Intentá nuevamente."
            }
            is NetworkResult.Exception -> "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
            is NetworkResult.Success -> ""
        }
    }
}
