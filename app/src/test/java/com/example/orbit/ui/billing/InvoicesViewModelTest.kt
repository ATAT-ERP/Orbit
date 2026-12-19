package com.example.orbit.ui.billing

import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.CreditNoteItemDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.model.PointOfSaleDto
import com.example.orbit.data.network.BillingService
import com.example.orbit.data.repository.BillingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class InvoicesViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val otraEmpresa = CompanyDto(id = "3f2a18c6-5d71-4c02-9b44-7e1d6a0c8b35", name = "Segunda")

    private val facturaEmitida = factura(
        id = 1,
        pointOfSale = 10,
        pointOfSaleNumber = "00001",
        invoiceType = 1,
        status = "issued",
        number = 15,
        issueDate = "2026-11-10",
        receiverName = "Cliente Uno SA",
        receiverDocumentNumber = "30711111119",
        createdAt = "2026-11-10T10:00:00Z"
    )

    private val facturaBorrador = factura(
        id = 2,
        pointOfSale = 11,
        pointOfSaleNumber = "00002",
        invoiceType = 6,
        status = "draft",
        number = null,
        issueDate = null,
        receiverName = "Consumidor Final",
        receiverDocumentNumber = "20333444",
        createdAt = "2026-11-12T10:00:00Z"
    )

    private val notaEmitida = notaDeCredito(
        id = 1,
        pointOfSale = 10,
        creditNoteType = 3,
        number = 15,
        issueDate = "2026-11-20",
        createdAt = "2026-11-21T10:00:00Z"
    )

    private val puntosDeVenta = listOf(PointOfSaleDto(10, "00001"), PointOfSaleDto(11, "00002"))

    private lateinit var service: FakeBillingService

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        service = FakeBillingService(
            facturas = mapOf(empresa.id to listOf(facturaEmitida, facturaBorrador)),
            notas = mapOf(empresa.id to listOf(notaEmitida)),
            puntos = puntosDeVenta
        )
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun abrir(): InvoicesViewModel {
        ActiveCompany.select(empresa)
        return InvoicesViewModel(BillingRepository(service))
    }

    private fun InvoicesViewModel.visibles(): List<String> =
        (uiState.value.result as InvoicesResult.Content).rows.map { "${it.kind}-${it.id}" }

    @Test
    fun `sin filtros muestra facturas y notas de credito de la mas reciente a la mas vieja`() {
        val viewModel = abrir()

        assertEquals(listOf("CREDIT_NOTE-1", "INVOICE-2", "INVOICE-1"), viewModel.visibles())
        assertEquals(puntosDeVenta, viewModel.uiState.value.pointsOfSale)
    }

    @Test
    fun `el tipo de documento se aplica enseguida y limpia los demas filtros`() {
        val viewModel = abrir()
        viewModel.updateFilters { it.copy(receiver = "consumidor") }

        viewModel.selectKind(BillingDocumentKind.INVOICE)

        assertEquals(BillingFilters(kind = BillingDocumentKind.INVOICE), viewModel.uiState.value.filters)
        assertEquals(listOf("INVOICE-2", "INVOICE-1"), viewModel.visibles())
    }

    @Test
    fun `los cambios se aplican recien al buscar`() {
        val viewModel = abrir()

        viewModel.updateFilters { it.copy(status = "draft") }
        assertEquals(true, viewModel.uiState.value.filtersChanged)
        assertEquals(3, viewModel.visibles().size)

        viewModel.search()

        assertEquals(false, viewModel.uiState.value.filtersChanged)
        assertEquals(listOf("INVOICE-2"), viewModel.visibles())
    }

    @Test
    fun `el receptor busca en el nombre y en el documento sin importar mayusculas`() {
        val viewModel = abrir()

        viewModel.updateFilters { it.copy(receiver = " cliente UNO ") }
        viewModel.search()
        assertEquals(listOf("CREDIT_NOTE-1", "INVOICE-1"), viewModel.visibles())

        viewModel.updateFilters { it.copy(receiver = "20333") }
        viewModel.search()
        assertEquals(listOf("INVOICE-2"), viewModel.visibles())
    }

    @Test
    fun `el numero con punto de venta solo encuentra facturas de ese punto`() {
        val viewModel = abrir()
        viewModel.selectKind(BillingDocumentKind.INVOICE)

        viewModel.updateFilters { it.copy(number = "00001-00000015") }
        viewModel.search()
        assertEquals(listOf("INVOICE-1"), viewModel.visibles())

        viewModel.updateFilters { it.copy(number = "2-15") }
        viewModel.search()
        assertEquals(InvoicesResult.Empty, viewModel.uiState.value.result)
    }

    @Test
    fun `sin tipo de documento el numero es solo el correlativo`() {
        val viewModel = abrir()

        viewModel.updateFilters { it.copy(number = "15") }
        viewModel.search()
        assertEquals(listOf("CREDIT_NOTE-1", "INVOICE-1"), viewModel.visibles())

        viewModel.updateFilters { it.copy(number = "00001-15") }
        viewModel.search()
        assertEquals("Ingresá un correlativo de hasta 8 dígitos.", viewModel.uiState.value.numberError)
        assertEquals(listOf("CREDIT_NOTE-1", "INVOICE-1"), viewModel.visibles())
    }

    @Test
    fun `corregir el numero quita el aviso`() {
        val viewModel = abrir()
        viewModel.selectKind(BillingDocumentKind.INVOICE)
        viewModel.updateFilters { it.copy(number = "abc") }
        viewModel.search()
        assertEquals(
            "Ingresá un correlativo o punto de venta y correlativo separados por guion.",
            viewModel.uiState.value.numberError
        )

        viewModel.updateFilters { it.copy(number = "15") }

        assertNull(viewModel.uiState.value.numberError)
    }

    @Test
    fun `el punto de venta filtra las facturas`() {
        val viewModel = abrir()
        viewModel.selectKind(BillingDocumentKind.INVOICE)

        viewModel.updateFilters { it.copy(pointOfSaleId = 11) }
        viewModel.search()

        assertEquals(listOf("INVOICE-2"), viewModel.visibles())
    }

    @Test
    fun `las fechas usan la emision y dejan afuera los comprobantes sin emitir`() {
        val viewModel = abrir()

        viewModel.updateFilters {
            it.copy(dateFrom = LocalDate.of(2026, 11, 1), dateTo = LocalDate.of(2026, 11, 15))
        }
        viewModel.search()

        assertEquals(listOf("INVOICE-1"), viewModel.visibles())
    }

    @Test
    fun `el tipo de comprobante filtra por codigo fiscal`() {
        val viewModel = abrir()

        viewModel.updateFilters { it.copy(type = 3) }
        viewModel.search()

        assertEquals(listOf("CREDIT_NOTE-1"), viewModel.visibles())
    }

    @Test
    fun `sin coincidencias queda vacio y limpiar recupera la lista completa`() {
        val viewModel = abrir()
        viewModel.updateFilters { it.copy(status = "cancelled") }
        viewModel.search()
        assertEquals(InvoicesResult.Empty, viewModel.uiState.value.result)

        viewModel.clearFilters()

        assertEquals(BillingFilters(), viewModel.uiState.value.filters)
        assertEquals(3, viewModel.visibles().size)
    }

    @Test
    fun `filtrar no vuelve a consultar el backend`() {
        val viewModel = abrir()

        viewModel.updateFilters { it.copy(status = "issued") }
        viewModel.search()
        viewModel.clearFilters()

        assertEquals(1, service.consultas)
    }

    @Test
    fun `al cambiar de empresa se borran los filtros`() {
        val viewModel = abrir()
        viewModel.selectKind(BillingDocumentKind.CREDIT_NOTE)

        ActiveCompany.select(otraEmpresa)

        assertEquals(BillingFilters(), viewModel.uiState.value.filters)
        assertEquals(InvoicesResult.Empty, viewModel.uiState.value.result)
    }

    private class FakeBillingService(
        private val facturas: Map<String, List<InvoiceDto>>,
        private val notas: Map<String, List<CreditNoteDto>>,
        private val puntos: List<PointOfSaleDto>
    ) : BillingService {
        var consultas = 0

        override suspend fun getInvoices(companyId: String): Response<List<InvoiceDto>> {
            consultas++
            return Response.success(facturas[companyId].orEmpty())
        }

        override suspend fun getInvoice(companyId: String, invoiceId: Int): Response<InvoiceDto> =
            error("La lista no consulta el detalle")

        override suspend fun getCreditNotes(companyId: String): Response<List<CreditNoteDto>> =
            Response.success(notas[companyId].orEmpty())

        override suspend fun getCreditNote(companyId: String, creditNoteId: Int): Response<CreditNoteDto> =
            error("La lista no consulta el detalle")

        override suspend fun getCreditNoteItems(
            companyId: String,
            creditNoteId: Int
        ): Response<List<CreditNoteItemDto>> = error("La lista no consulta ítems")

        override suspend fun getPointsOfSale(companyId: String): Response<List<PointOfSaleDto>> =
            Response.success(puntos)
    }
}

private fun factura(
    id: Int,
    pointOfSale: Int,
    pointOfSaleNumber: String,
    invoiceType: Int,
    status: String,
    number: Int?,
    issueDate: String?,
    receiverName: String,
    receiverDocumentNumber: String,
    createdAt: String
) = InvoiceDto(
    id = id,
    pointOfSale = pointOfSale,
    pointOfSaleNumber = pointOfSaleNumber,
    invoiceType = invoiceType,
    invoiceTypeDisplay = "Factura",
    status = status,
    number = number,
    formattedNumber = number?.let { "$pointOfSaleNumber-${it.toString().padStart(8, '0')}" },
    issueDate = issueDate,
    conceptDisplay = "Productos",
    serviceDateFrom = null,
    serviceDateTo = null,
    dueDate = null,
    receiverName = receiverName,
    receiverVatCondition = 1,
    receiverDocumentType = 80,
    receiverDocumentNumber = receiverDocumentNumber,
    receiverAddress = "Calle 123",
    items = emptyList(),
    taxes = emptyList(),
    netTaxed = "1000.00",
    netUntaxed = "0.00",
    netExempt = "0.00",
    vatAmount = "210.00",
    total = "1210.00",
    issuerLegalName = null,
    issuerTaxId = null,
    issuerAddress = null,
    issuerVatCondition = null,
    issuerGrossIncome = null,
    issuerActivityStartDate = null,
    createdAt = createdAt
)

private fun notaDeCredito(
    id: Int,
    pointOfSale: Int,
    creditNoteType: Int,
    number: Int?,
    issueDate: String?,
    createdAt: String
) = CreditNoteDto(
    id = id,
    pointOfSale = pointOfSale,
    creditNoteType = creditNoteType,
    status = "issued",
    number = number,
    issueDate = issueDate,
    creditNoteInvoices = emptyList(),
    receiverName = "Cliente Uno SA",
    receiverVatCondition = 1,
    receiverDocumentType = 80,
    receiverDocumentNumber = "30711111119",
    receiverAddress = "Calle 123",
    netTaxed = "100.00",
    netUntaxed = "0.00",
    netExempt = "0.00",
    vatAmount = "21.00",
    total = "121.00",
    issuerLegalName = null,
    issuerTaxId = null,
    issuerAddress = null,
    issuerVatCondition = null,
    issuerGrossIncome = null,
    issuerActivityStartDate = null,
    createdAt = createdAt
)