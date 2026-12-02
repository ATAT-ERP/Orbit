package com.example.orbit.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.BillingRepository
import com.example.orbit.dto.CreditNoteDto
import com.example.orbit.dto.InvoiceDto
import com.example.orbit.dto.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.time.OffsetDateTime

enum class BillingDocumentKind { INVOICE, CREDIT_NOTE }

data class BillingDocumentRow(
    val kind: BillingDocumentKind,
    val id: Int,
    val type: String,
    val number: String,
    val issueDate: String?,
    val receiverName: String?,
    val status: String,
    val total: String,
    val createdAt: OffsetDateTime
)

sealed interface InvoicesUiState {
    data object Loading : InvoicesUiState
    data class Content(val rows: List<BillingDocumentRow>) : InvoicesUiState
    data object Empty : InvoicesUiState
    data class Error(val message: String) : InvoicesUiState
}

class InvoicesViewModel(private val billingRepository: BillingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<InvoicesUiState>(InvoicesUiState.Loading)
    val uiState: StateFlow<InvoicesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                loadDocuments(company.id)
            }
        }
    }

    fun retry() {
        val company = ActiveCompany.current.value ?: return
        loadDocuments(company.id)
    }

    private fun loadDocuments(companyId: String) {
        _uiState.value = InvoicesUiState.Loading
        viewModelScope.launch {
            val invoices = billingRepository.getInvoices(companyId)
            val creditNotes = billingRepository.getCreditNotes(companyId)
            if (invoices !is NetworkResult.Success || creditNotes !is NetworkResult.Success) {
                _uiState.value = InvoicesUiState.Error(
                    listOf(invoices to "facturas", creditNotes to "notas de crédito")
                        .filter { (result, _) -> result !is NetworkResult.Success }
                        .joinToString(" ") { (result, label) ->
                            "No se pudieron cargar $label. ${errorDetail(result)}"
                        }
                )
                return@launch
            }

            val points = billingRepository.getPointsOfSale(companyId)
            val pointNumbers = if (points is NetworkResult.Success) {
                points.data.associate { it.id to it.number }
            } else {
                emptyMap()
            }

            val rows = (invoices.data.map { invoiceRow(it) } +
                    creditNotes.data.map { creditNoteRow(it, pointNumbers) })
                .sortedWith(
                    compareByDescending<BillingDocumentRow> { it.createdAt }
                        .thenByDescending { it.id }
                )
            _uiState.value = if (rows.isEmpty()) {
                InvoicesUiState.Empty
            } else {
                InvoicesUiState.Content(rows)
            }
        }
    }

    private fun errorDetail(result: NetworkResult<*>): String {
        return when (result) {
            is NetworkResult.Error -> when (result.httpCode) {
                403 -> "No tenés permiso para consultar los datos de esta compañía."
                404 -> "La compañía necesita un perfil fiscal para consultar sus comprobantes."
                else -> "Intentá nuevamente."
            }
            is NetworkResult.Exception -> "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
            is NetworkResult.Success -> ""
        }
    }

    private fun invoiceRow(invoice: InvoiceDto) = BillingDocumentRow(
        kind = BillingDocumentKind.INVOICE,
        id = invoice.id,
        type = invoice.invoiceTypeDisplay,
        number = invoice.formattedNumber ?: "Sin número",
        issueDate = invoice.issueDate,
        receiverName = invoice.receiverName,
        status = invoice.status,
        total = invoice.total,
        createdAt = OffsetDateTime.parse(invoice.createdAt)
    )

    private fun creditNoteRow(creditNote: CreditNoteDto, pointNumbers: Map<Int, String>) =
        BillingDocumentRow(
            kind = BillingDocumentKind.CREDIT_NOTE,
            id = creditNote.id,
            type = BillingLabels.creditNoteType(creditNote.creditNoteType),
            number = if (creditNote.number == null) {
                "Sin número"
            } else {
                "${pointNumbers[creditNote.pointOfSale] ?: "ID ${creditNote.pointOfSale}"} · ${creditNote.number}"
            },
            issueDate = creditNote.issueDate,
            receiverName = creditNote.receiverName,
            status = creditNote.status,
            total = creditNote.total,
            createdAt = OffsetDateTime.parse(creditNote.createdAt)
        )
}