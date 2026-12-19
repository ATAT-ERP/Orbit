package com.example.orbit.ui.accounting

import com.example.orbit.data.model.AccountDto
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.GeneralLedgerRowDto
import com.example.orbit.data.model.JournalEntryDetailDto
import com.example.orbit.data.model.JournalEntryDto
import com.example.orbit.data.model.TrialBalanceRowDto
import com.example.orbit.data.network.AccountingService
import com.example.orbit.data.repository.AccountingRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class JournalEntriesViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val otraEmpresa = CompanyDto(id = "3f2a18c6-5d71-4c02-9b44-7e1d6a0c8b35", name = "Segunda")

    private val primero = JournalEntryDto(1, 1, "2026-11-01", "Apertura", "POSTED")
    private val segundo = JournalEntryDto(2, 2, "2026-11-05", "Cobro", "REVERSED")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun abrir(service: FakeAccountingService): JournalEntriesViewModel {
        ActiveCompany.select(empresa)
        return JournalEntriesViewModel(AccountingRepository(service))
    }

    @Test
    fun `al abrir consulta el historial sin filtros y muestra primero el mas reciente`() {
        val service = FakeAccountingService(listOf(primero, segundo))

        val viewModel = abrir(service)

        assertEquals(listOf(Consulta()), service.consultas)
        assertEquals(
            JournalEntriesResult.Content(listOf(segundo, primero)),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun `buscar envia el origen y las fechas al backend`() {
        val service = FakeAccountingService(listOf(primero))
        val viewModel = abrir(service)

        viewModel.updateFilters {
            it.copy(
                sourceType = "MANUAL",
                dateFrom = LocalDate.of(2026, 11, 1),
                dateTo = LocalDate.of(2026, 11, 30)
            )
        }
        assertEquals(1, service.consultas.size)
        viewModel.search()

        assertEquals(
            Consulta(sourceType = "MANUAL", dateFrom = "2026-11-01", dateTo = "2026-11-30"),
            service.consultas.last()
        )
    }

    @Test
    fun `la pestana consulta su estado con los filtros cargados`() {
        val service = FakeAccountingService(listOf(segundo))
        val viewModel = abrir(service)
        viewModel.updateFilters { it.copy(sourceType = "INVOICE") }

        viewModel.selectStatus("REVERSED")

        assertEquals("REVERSED", viewModel.uiState.value.status)
        assertEquals(Consulta(status = "REVERSED", sourceType = "INVOICE"), service.consultas.last())
    }

    @Test
    fun `sin resultados distingue si se buscaba con filtros`() {
        val service = FakeAccountingService(emptyList())
        val viewModel = abrir(service)
        assertEquals(JournalEntriesResult.Empty(filtered = false), viewModel.uiState.value.result)

        viewModel.updateFilters { it.copy(sourceType = "PAYMENT") }
        viewModel.search()

        assertEquals(JournalEntriesResult.Empty(filtered = true), viewModel.uiState.value.result)
    }

    @Test
    fun `limpiar filtros vuelve a consultar sin filtros y conserva la pestana`() {
        val service = FakeAccountingService(listOf(primero))
        val viewModel = abrir(service)
        viewModel.selectStatus("POSTED")
        viewModel.updateFilters { it.copy(sourceType = "MANUAL", dateFrom = LocalDate.of(2026, 11, 1)) }
        viewModel.search()

        viewModel.clearFilters()

        assertEquals(JournalEntryFilters(), viewModel.uiState.value.filters)
        assertEquals(Consulta(status = "POSTED"), service.consultas.last())
    }

    @Test
    fun `una fecha rechazada por el backend pide revisar las fechas`() {
        val cuerpo = """{"accounting_date_from":["Date has wrong format."]}"""
            .toResponseBody("application/json".toMediaType())
        val service = FakeAccountingService(respuesta = { Response.error(400, cuerpo) })

        val viewModel = abrir(service)

        assertEquals(
            JournalEntriesResult.Error("Revisá las fechas ingresadas e intentá nuevamente."),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun `al cambiar de empresa vuelve a la pestana Todos sin filtros`() {
        val service = FakeAccountingService(listOf(primero))
        val viewModel = abrir(service)
        viewModel.selectStatus("REVERSED")
        viewModel.updateFilters { it.copy(sourceType = "MANUAL") }

        ActiveCompany.select(otraEmpresa)

        assertEquals(JournalEntriesUiState(result = viewModel.uiState.value.result), viewModel.uiState.value)
        assertEquals(Consulta(companyId = otraEmpresa.id), service.consultas.last())
    }

    private data class Consulta(
        val companyId: String = "9964b55a-ef5a-4745-b4a5-9c4e053550a8",
        val status: String? = null,
        val sourceType: String? = null,
        val dateFrom: String? = null,
        val dateTo: String? = null
    )

    private class FakeAccountingService(
        private val asientos: List<JournalEntryDto> = emptyList(),
        private val respuesta: () -> Response<List<JournalEntryDto>> = { Response.success(asientos) }
    ) : AccountingService {
        val consultas = mutableListOf<Consulta>()

        override suspend fun getJournalEntries(
            companyId: String,
            status: String?,
            sourceType: String?,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDto>> {
            consultas += Consulta(companyId, status, sourceType, dateFrom, dateTo)
            return respuesta()
        }

        override suspend fun getJournalEntry(companyId: String, entryId: Int): Response<JournalEntryDetailDto> =
            error("La lista no consulta el detalle")

        override suspend fun getAccounts(companyId: String): Response<List<AccountDto>> =
            error("La lista no consulta cuentas")

        override suspend fun getDailyJournal(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDetailDto>> = error("La lista no consulta reportes")

        override suspend fun getGeneralLedger(
            companyId: String,
            accountId: Int,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<GeneralLedgerRowDto>> = error("La lista no consulta reportes")

        override suspend fun getTrialBalance(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<TrialBalanceRowDto>> = error("La lista no consulta reportes")
    }
}