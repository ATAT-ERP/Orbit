package com.example.orbit.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.model.PointOfSaleDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.BillingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    val createdAt: OffsetDateTime,
    // Datos que solo usan los filtros
    val typeCode: Int,
    val correlative: Int?,
    val pointOfSaleId: Int,
    val pointOfSaleNumber: String?,
    val receiverDocumentNumber: String?
)

// Filtros de la lista; kind null muestra facturas y notas de crédito
data class BillingFilters(
    val kind: BillingDocumentKind? = null,
    val receiver: String = "",
    val number: String = "",
    val status: String? = null,
    val type: Int? = null,
    val pointOfSaleId: Int? = null,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null
) {
    val activeCount: Int
        get() = listOf(
            kind != null,
            receiver.isNotBlank(),
            number.isNotBlank(),
            status != null,
            type != null,
            pointOfSaleId != null,
            dateFrom != null,
            dateTo != null
        ).count { it }
}

sealed interface InvoicesResult {
    data object Loading : InvoicesResult
    data class Content(val rows: List<BillingDocumentRow>) : InvoicesResult
    data object Empty : InvoicesResult
    data class Error(val message: String) : InvoicesResult
}

data class InvoicesUiState(
    val filters: BillingFilters = BillingFilters(),
    val pointsOfSale: List<PointOfSaleDto> = emptyList(),
    // Hay cambios en los filtros que todavía no se aplicaron con Buscar
    val filtersChanged: Boolean = false,
    val numberError: String? = null,
    val result: InvoicesResult = InvoicesResult.Loading
)

class InvoicesViewModel(private val billingRepository: BillingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(InvoicesUiState())
    val uiState: StateFlow<InvoicesUiState> = _uiState.asStateFlow()

    // Lista completa de la compañía (null si no se pudo cargar): los filtros se aplican sobre ella
    private var allRows: List<BillingDocumentRow>? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _uiState.value = InvoicesUiState()
                loadDocuments(company.id)
            }
        }
    }

    fun retry() {
        val company = ActiveCompany.current.value ?: return
        loadDocuments(company.id)
    }

    fun updateFilters(change: (BillingFilters) -> BillingFilters) {
        _uiState.update {
            it.copy(filters = change(it.filters), filtersChanged = true, numberError = null)
        }
    }

    // Cambiar el tipo de documento limpia los demás filtros y se aplica enseguida
    fun selectKind(kind: BillingDocumentKind?) {
        _uiState.update { it.copy(filters = BillingFilters(kind = kind), numberError = null) }
        applyFilters()
    }

    fun search() {
        val filters = _uiState.value.filters
        val number = filters.number.trim()
        val pattern = if (filters.kind == BillingDocumentKind.INVOICE) INVOICE_NUMBER else CORRELATIVE
        if (number.isNotEmpty() && !pattern.matches(number)) {
            _uiState.update {
                it.copy(
                    numberError = if (filters.kind == BillingDocumentKind.INVOICE) {
                        "Ingresá un correlativo o punto de venta y correlativo separados por guion."
                    } else {
                        "Ingresá un correlativo de hasta 8 dígitos."
                    }
                )
            }
            return
        }
        if (allRows == null) retry() else applyFilters()
    }

    fun clearFilters() {
        _uiState.update { it.copy(filters = BillingFilters(), numberError = null) }
        if (allRows == null) retry() else applyFilters()
    }

    private fun applyFilters() {
        val rows = allRows
        _uiState.update { state ->
            state.copy(
                filtersChanged = false,
                result = when {
                    rows == null -> state.result
                    else -> rows.filter { it.matches(state.filters) }.let { filtered ->
                        if (filtered.isEmpty()) InvoicesResult.Empty else InvoicesResult.Content(filtered)
                    }
                }
            )
        }
    }

    private fun loadDocuments(companyId: String) {
        loadJob?.cancel()
        allRows = null
        _uiState.update { it.copy(result = InvoicesResult.Loading) }
        loadJob = viewModelScope.launch {
            val invoices = billingRepository.getInvoices(companyId)
            val creditNotes = billingRepository.getCreditNotes(companyId)
            if (invoices !is NetworkResult.Success || creditNotes !is NetworkResult.Success) {
                _uiState.update { state ->
                    state.copy(
                        result = InvoicesResult.Error(
                            listOf(invoices to "facturas", creditNotes to "notas de crédito")
                                .filter { (result, _) -> result !is NetworkResult.Success }
                                .joinToString(" ") { (result, label) ->
                                    "No se pudieron cargar $label. ${errorDetail(result)}"
                                }
                        )
                    )
                }
                return@launch
            }

            val points = billingRepository.getPointsOfSale(companyId)
            val pointsOfSale = if (points is NetworkResult.Success) points.data else emptyList()
            val pointNumbers = pointsOfSale.associate { it.id to it.number }

            allRows = (invoices.data.map { invoiceRow(it) } +
                    creditNotes.data.map { creditNoteRow(it, pointNumbers) })
                .sortedWith(
                    compareByDescending<BillingDocumentRow> { it.createdAt }
                        .thenByDescending { it.id }
                )
            _uiState.update { it.copy(pointsOfSale = pointsOfSale) }
            applyFilters()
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
        createdAt = OffsetDateTime.parse(invoice.createdAt),
        typeCode = invoice.invoiceType,
        correlative = invoice.number,
        pointOfSaleId = invoice.pointOfSale,
        pointOfSaleNumber = invoice.pointOfSaleNumber,
        receiverDocumentNumber = invoice.receiverDocumentNumber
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
            createdAt = OffsetDateTime.parse(creditNote.createdAt),
            typeCode = creditNote.creditNoteType,
            correlative = creditNote.number,
            pointOfSaleId = creditNote.pointOfSale,
            pointOfSaleNumber = null,
            receiverDocumentNumber = creditNote.receiverDocumentNumber
        )

    private companion object {
        // Correlativo (15) o punto de venta y correlativo (00001-00000015); este último solo en facturas
        val INVOICE_NUMBER = Regex("""^(\d{1,5}-)?\d{1,8}$""")
        val CORRELATIVE = Regex("""^\d{1,8}$""")
    }
}

// Las fechas AAAA-MM-DD se comparan como texto; sin fecha de emisión no entra en un rango
private fun BillingDocumentRow.matches(filters: BillingFilters): Boolean {
    if (filters.kind != null && kind != filters.kind) return false
    if (filters.status != null && status != filters.status) return false
    if (filters.type != null && typeCode != filters.type) return false
    val from = filters.dateFrom?.toString()
    if (from != null && (issueDate == null || issueDate < from)) return false
    val to = filters.dateTo?.toString()
    if (to != null && (issueDate == null || issueDate > to)) return false
    val receiver = filters.receiver.trim()
    if (receiver.isNotEmpty() &&
        receiverName?.contains(receiver, ignoreCase = true) != true &&
        receiverDocumentNumber?.contains(receiver, ignoreCase = true) != true
    ) return false
    val number = filters.number.trim()
    if (number.isNotEmpty()) {
        val parts = number.split("-")
        if (correlative != parts.last().toInt()) return false
        if (parts.size == 2 && pointOfSaleNumber?.toIntOrNull() != parts.first().toInt()) return false
    }
    if (filters.kind == BillingDocumentKind.INVOICE &&
        filters.pointOfSaleId != null &&
        pointOfSaleId != filters.pointOfSaleId
    ) return false
    return true
}