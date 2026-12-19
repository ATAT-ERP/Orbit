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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ChartOfAccountsViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val otraEmpresa = CompanyDto(id = "3f2a18c6-5d71-4c02-9b44-7e1d6a0c8b35", name = "Segunda")

    private val caja = AccountDto(1, "1.1.01", "Caja", "ASSET", true)
    private val banco = AccountDto(2, "1.1.10", "Banco Nación", "ASSET", true)
    private val deudores = AccountDto(3, "1.1.2", "Deudores por ventas", "ASSET", false)
    private val proveedores = AccountDto(4, "2.1.01", "Proveedores", "LIABILITY", true)
    private val ventas = AccountDto(5, "4.1.01", "Ventas", "REVENUE", true)
    private val gastos = AccountDto(6, "5.1.01", "Gastos de crédito", "EXPENSE", true)

    // NexusBack ordena por código como texto, sin agrupar
    private val plan = listOf(gastos, caja, banco, deudores, ventas, proveedores)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun abrir(service: FakeAccountingService): ChartOfAccountsViewModel {
        ActiveCompany.select(empresa)
        return ChartOfAccountsViewModel(AccountingRepository(service))
    }

    @Test
    fun `al abrir agrupa las cuentas por tipo y las ordena por codigo`() {
        val service = FakeAccountingService(plan)

        val viewModel = abrir(service)

        assertEquals(listOf(empresa.id), service.consultas)
        assertEquals(
            ChartOfAccountsResult.Content(
                listOf(
                    AccountGroup("ASSET", listOf(caja, deudores, banco)),
                    AccountGroup("LIABILITY", listOf(proveedores)),
                    AccountGroup("REVENUE", listOf(ventas)),
                    AccountGroup("EXPENSE", listOf(gastos))
                )
            ),
            viewModel.uiState.value.result
        )
        assertFalse(viewModel.uiState.value.isExpanded("ASSET"))
    }

    @Test
    fun `una empresa sin cuentas muestra el estado vacio`() {
        val viewModel = abrir(FakeAccountingService(emptyList()))

        assertEquals(ChartOfAccountsResult.Empty, viewModel.uiState.value.result)
    }

    @Test
    fun `tocar un grupo lo abre y tocarlo de nuevo lo cierra`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.toggleGroup("ASSET")
        assertTrue(viewModel.uiState.value.isExpanded("ASSET"))
        assertFalse(viewModel.uiState.value.isExpanded("LIABILITY"))

        viewModel.toggleGroup("ASSET")
        assertFalse(viewModel.uiState.value.isExpanded("ASSET"))
    }

    @Test
    fun `la busqueda por nombre ignora mayusculas y acentos y deja cada cuenta en su grupo`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.updateQuery("CREDITO")

        assertEquals(listOf(AccountGroup("EXPENSE", listOf(gastos))), viewModel.uiState.value.visibleGroups)
        assertTrue(viewModel.uiState.value.isExpanded("EXPENSE"))
    }

    @Test
    fun `la busqueda por codigo y luego limpiarla vuelve al arbol como estaba`() {
        val viewModel = abrir(FakeAccountingService(plan))
        viewModel.toggleGroup("LIABILITY")

        viewModel.updateQuery("1.1.1")
        assertEquals(listOf(AccountGroup("ASSET", listOf(banco))), viewModel.uiState.value.visibleGroups)

        viewModel.updateQuery("")
        val state = viewModel.uiState.value
        assertEquals(4, state.visibleGroups.size)
        assertTrue(state.isExpanded("LIABILITY"))
        assertFalse(state.isExpanded("ASSET"))
    }

    @Test
    fun `sin coincidencias no queda ningun grupo`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.updateQuery("inexistente")

        assertTrue(viewModel.uiState.value.visibleGroups.isEmpty())
    }

    @Test
    fun `abrir una cuenta muestra su detalle y cerrarlo lo oculta`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.openAccount(deudores)
        assertEquals(deudores, viewModel.uiState.value.selectedAccount)

        viewModel.closeAccount()
        assertNull(viewModel.uiState.value.selectedAccount)
    }

    @Test
    fun `sin permiso muestra el mensaje de la web`() {
        val cuerpo = """{"detail":"No tiene permiso."}""".toResponseBody("application/json".toMediaType())
        val viewModel = abrir(FakeAccountingService(respuesta = { Response.error(403, cuerpo) }))

        assertEquals(
            ChartOfAccountsResult.Error("No tenés permiso para consultar el plan de cuentas de esta compañía."),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun `sin conexion muestra el error y reintentar vuelve a consultar`() {
        var fallar = true
        val service = FakeAccountingService(respuesta = {
            if (fallar) throw IOException("sin red") else Response.success(plan)
        })
        val viewModel = abrir(service)
        assertEquals(
            ChartOfAccountsResult.Error("No se pudo conectar. Revisá tu conexión e intentá de nuevo."),
            viewModel.uiState.value.result
        )

        fallar = false
        viewModel.retry()

        assertEquals(2, service.consultas.size)
        assertTrue(viewModel.uiState.value.result is ChartOfAccountsResult.Content)
    }

    @Test
    fun `al cambiar de empresa limpia la busqueda y los grupos y consulta la nueva`() {
        val service = FakeAccountingService(plan)
        val viewModel = abrir(service)
        viewModel.toggleGroup("ASSET")
        viewModel.updateQuery("caja")
        viewModel.openAccount(caja)

        ActiveCompany.select(otraEmpresa)

        val state = viewModel.uiState.value
        assertEquals(ChartOfAccountsUiState(result = state.result), state)
        assertEquals(otraEmpresa.id, service.consultas.last())
    }

    private class FakeAccountingService(
        private val cuentas: List<AccountDto> = emptyList(),
        private val respuesta: () -> Response<List<AccountDto>> = { Response.success(cuentas) }
    ) : AccountingService {
        val consultas = mutableListOf<String>()

        override suspend fun getAccounts(companyId: String): Response<List<AccountDto>> {
            consultas += companyId
            return respuesta()
        }

        override suspend fun getJournalEntries(
            companyId: String,
            status: String?,
            sourceType: String?,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDto>> = error("El plan de cuentas no consulta asientos")

        override suspend fun getJournalEntry(companyId: String, entryId: Int): Response<JournalEntryDetailDto> =
            error("El plan de cuentas no consulta asientos")

        override suspend fun getDailyJournal(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<JournalEntryDetailDto>> = error("El plan de cuentas no consulta reportes")

        override suspend fun getGeneralLedger(
            companyId: String,
            accountId: Int,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<GeneralLedgerRowDto>> = error("El plan de cuentas no consulta reportes")

        override suspend fun getTrialBalance(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<TrialBalanceRowDto>> = error("El plan de cuentas no consulta reportes")
    }
}