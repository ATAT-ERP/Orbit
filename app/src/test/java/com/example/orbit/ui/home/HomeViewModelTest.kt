package com.example.orbit.ui.home

import com.example.orbit.data.model.AccountDto
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.CreditNoteDto
import com.example.orbit.data.model.CreditNoteItemDto
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.DeadlineStatusDto
import com.example.orbit.data.model.GeneralLedgerRowDto
import com.example.orbit.data.model.InvoiceDto
import com.example.orbit.data.model.JournalEntryDetailDto
import com.example.orbit.data.model.JournalEntryDto
import com.example.orbit.data.model.PointOfSaleDto
import com.example.orbit.data.model.TrialBalanceRowDto
import com.example.orbit.data.network.AccountingService
import com.example.orbit.data.network.BillingService
import com.example.orbit.data.network.DeadlineService
import com.example.orbit.data.repository.AccountingRepository
import com.example.orbit.data.repository.BillingRepository
import com.example.orbit.data.repository.DeadlineRepository
import com.example.orbit.data.session.ActiveCompany
import com.example.orbit.ui.deadlines.vencimiento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")

    private val completada = vencimiento("a1", "Monotributo", "2026-12-05", status = "completed")
    private val vencida = vencimiento("a2", "IVA", "2026-12-10", overdue = true)
    private val proxima = vencimiento("a3", "Ingresos brutos", "2026-12-17", dueSoon = true)
    private val otraProxima = vencimiento("a4", "Cargas sociales", "2026-12-20", dueSoon = true)
    private val pendiente = vencimiento("a5", "Ganancias", "2027-01-14")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        ActiveCompany.select(empresa)
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun abrir(vencimientos: FakeDeadlineService): HomeViewModel = HomeViewModel(
        AccountingRepository(FakeAccountingService()),
        BillingRepository(FakeBillingService()),
        DeadlineRepository(vencimientos)
    )

    @Test
    fun `el resumen cuenta atrasados, pendientes y proximos de la empresa activa`() {
        val service = FakeDeadlineService({ Response.success(listOf(completada, vencida, proxima, otraProxima, pendiente)) })
        val viewModel = abrir(service)

        viewModel.refreshDeadlines()

        val resumen = (viewModel.deadlinesState.value as HomeDeadlinesState.Content).summary
        assertEquals(1, resumen.overdue)
        assertEquals(4, resumen.pending)
        assertEquals(2, resumen.upcoming)
        assertEquals(listOf(empresa.id), service.consultas)
    }

    @Test
    fun `muestra los tres primeros pendientes sin los completados`() {
        val viewModel = abrir(FakeDeadlineService({ Response.success(listOf(completada, vencida, proxima, otraProxima, pendiente)) }))

        viewModel.refreshDeadlines()

        val resumen = (viewModel.deadlinesState.value as HomeDeadlinesState.Content).summary
        assertEquals(listOf("a2", "a3", "a4"), resumen.next.map { it.id })
    }

    @Test
    fun `sin atrasados ni pendientes el resumen queda en cero`() {
        val viewModel = abrir(FakeDeadlineService({ Response.success(listOf(completada)) }))

        viewModel.refreshDeadlines()

        assertEquals(
            HomeDeadlinesState.Content(DeadlinesSummary(overdue = 0, pending = 0, upcoming = 0, next = emptyList())),
            viewModel.deadlinesState.value
        )
    }

    @Test
    fun `si fallan los vencimientos el resumen contable se sigue mostrando`() {
        val viewModel = abrir(FakeDeadlineService({ throw IOException("sin red") }))

        viewModel.refreshDeadlines()

        assertEquals(
            HomeDeadlinesState.Error("No se pudo conectar. Revisá tu conexión e intentá de nuevo."),
            viewModel.deadlinesState.value
        )
        assertTrue(viewModel.uiState.value is HomeUiState.Content)
    }

    @Test
    fun `al volver al inicio se consultan de nuevo los vencimientos`() {
        var lista = listOf(vencida)
        val service = FakeDeadlineService({ Response.success(lista) })
        val viewModel = abrir(service)
        viewModel.refreshDeadlines()

        lista = listOf(vencida.copy(status = "completed", overdue = false))
        viewModel.refreshDeadlines()

        assertEquals(2, service.consultas.size)
        assertEquals(0, (viewModel.deadlinesState.value as HomeDeadlinesState.Content).summary.overdue)
    }

    private class FakeDeadlineService(
        private val respuesta: () -> Response<List<DeadlineDto>>
    ) : DeadlineService {
        val consultas = mutableListOf<String>()

        override suspend fun getDeadlines(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<DeadlineDto>> {
            consultas += companyId
            return respuesta()
        }

        override suspend fun getDeadline(deadlineId: String): Response<DeadlineDto> =
            error("El inicio no consulta el detalle")

        override suspend fun updateStatus(deadlineId: String, body: DeadlineStatusDto): Response<DeadlineDto> =
            error("El inicio no completa vencimientos")
    }

    // El resumen contable no es parte de estos tests: devuelve listas vacías
    private class FakeAccountingService : AccountingService {
        override suspend fun getJournalEntries(
            companyId: String,
            status: String?,
            sourceType: String?,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDto>> = Response.success(emptyList())

        override suspend fun getJournalEntry(companyId: String, entryId: Int): Response<JournalEntryDetailDto> =
            error("No se usa")

        override suspend fun getAccounts(companyId: String): Response<List<AccountDto>> = error("No se usa")

        override suspend fun getDailyJournal(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDetailDto>> = error("No se usa")

        override suspend fun getGeneralLedger(
            companyId: String,
            accountId: Int,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<GeneralLedgerRowDto>> = error("No se usa")

        override suspend fun getTrialBalance(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<TrialBalanceRowDto>> = error("No se usa")
    }

    private class FakeBillingService : BillingService {
        override suspend fun getInvoices(companyId: String): Response<List<InvoiceDto>> = Response.success(emptyList())

        override suspend fun getInvoice(companyId: String, invoiceId: Int): Response<InvoiceDto> = error("No se usa")

        override suspend fun getCreditNotes(companyId: String): Response<List<CreditNoteDto>> = error("No se usa")

        override suspend fun getCreditNote(companyId: String, creditNoteId: Int): Response<CreditNoteDto> =
            error("No se usa")

        override suspend fun getCreditNoteItems(companyId: String, creditNoteId: Int): Response<List<CreditNoteItemDto>> =
            error("No se usa")

        override suspend fun getPointsOfSale(companyId: String): Response<List<PointOfSaleDto>> = error("No se usa")
    }
}