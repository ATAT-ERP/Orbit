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

    // Plan con niveles: 1 > 1.1 > 1.1.01 / 1.1.2 / 1.1.10, y 1.2.05 sin su cuenta 1.2
    private val activo = AccountDto(1, "1", "Activo", "ASSET", true)
    private val corriente = AccountDto(2, "1.1", "Activo corriente", "ASSET", true)
    private val caja = AccountDto(3, "1.1.01", "Caja", "ASSET", true)
    private val deudores = AccountDto(4, "1.1.2", "Deudores por ventas", "ASSET", false)
    private val banco = AccountDto(5, "1.1.10", "Banco Nación", "ASSET", true)
    private val rodados = AccountDto(6, "1.2.05", "Rodados", "ASSET", true)
    private val proveedores = AccountDto(7, "2.1.01", "Proveedores", "LIABILITY", true)
    private val gastos = AccountDto(8, "5.1.01", "Gastos de crédito", "EXPENSE", true)
    private val otra = AccountDto(9, "9.1", "Cuenta especial", "OTHER", true)

    // NexusBack ordena por código como texto, sin agrupar ni anidar
    private val plan = listOf(activo, corriente, caja, banco, deudores, rodados, proveedores, gastos, otra)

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

    private fun ChartOfAccountsViewModel.filas(): List<String> = uiState.value.rows.map { row ->
        when (row) {
            is ChartRow.Classification -> "${row.type} ${row.count}${if (row.expanded) " abierta" else ""}"
            is ChartRow.Account -> "${"  ".repeat(row.depth)}${row.node.account.code}"
        }
    }

    @Test
    fun `al abrir arma el arbol por codigo dentro de cada clasificacion`() {
        val service = FakeAccountingService(plan)

        val viewModel = abrir(service)

        assertEquals(listOf(empresa.id), service.consultas)
        val grupos = (viewModel.uiState.value.result as ChartOfAccountsResult.Content).groups
        assertEquals(listOf("ASSET", "LIABILITY", "EXPENSE", "OTHER"), grupos.map { it.type })
        val activos = grupos.first()
        // 1.2.05 no tiene padre 1.2 y cuelga de 1; las hijas de 1.1 van por código numérico
        assertEquals(
            listOf(
                AccountNode(
                    activo,
                    listOf(
                        AccountNode(
                            corriente,
                            listOf(AccountNode(caja, emptyList()), AccountNode(deudores, emptyList()), AccountNode(banco, emptyList()))
                        ),
                        AccountNode(rodados, emptyList())
                    )
                )
            ),
            activos.roots
        )
        assertEquals(6, activos.total)
        assertEquals(listOf("ASSET 6", "LIABILITY 1", "EXPENSE 1", "OTHER 1"), viewModel.filas())
    }

    @Test
    fun `una empresa sin cuentas muestra el estado vacio`() {
        val viewModel = abrir(FakeAccountingService(emptyList()))

        assertEquals(ChartOfAccountsResult.Empty, viewModel.uiState.value.result)
    }

    @Test
    fun `abrir clasificacion y agrupaciones muestra los niveles con su profundidad`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.toggleClassification("ASSET")
        viewModel.toggleAccount(activo.id)
        viewModel.toggleAccount(corriente.id)

        assertEquals(
            listOf("ASSET 6 abierta", "1", "  1.1", "    1.1.01", "    1.1.2", "    1.1.10", "  1.2.05", "LIABILITY 1", "EXPENSE 1", "OTHER 1"),
            viewModel.filas()
        )
        val banco = viewModel.uiState.value.rows.filterIsInstance<ChartRow.Account>().first { it.node.account.id == this.banco.id }
        assertEquals(listOf(activo, corriente), banco.parents)
    }

    @Test
    fun `abrir otra clasificacion cierra la anterior y conserva las agrupaciones`() {
        val viewModel = abrir(FakeAccountingService(plan))
        viewModel.toggleClassification("ASSET")
        viewModel.toggleAccount(activo.id)

        viewModel.toggleClassification("LIABILITY")
        assertEquals(listOf("ASSET 6", "LIABILITY 1 abierta", "2.1.01", "EXPENSE 1", "OTHER 1"), viewModel.filas())

        viewModel.toggleClassification("ASSET")
        assertEquals(listOf("ASSET 6 abierta", "1", "  1.1", "  1.2.05"), viewModel.filas().take(4))
    }

    @Test
    fun `la busqueda ignora mayusculas y acentos y muestra cada cuenta con su ubicacion`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.updateQuery("NACION")

        val filas = viewModel.uiState.value.rows
        assertEquals(listOf("ASSET 1 abierta", "1.1.10"), viewModel.filas())
        assertEquals(listOf(activo, corriente), (filas[1] as ChartRow.Account).parents)
    }

    @Test
    fun `la busqueda por codigo y luego limpiarla vuelve al arbol como estaba`() {
        val viewModel = abrir(FakeAccountingService(plan))
        viewModel.toggleClassification("ASSET")
        viewModel.toggleAccount(activo.id)
        val antes = viewModel.filas()

        viewModel.updateQuery("1.1.1")
        assertEquals(listOf("ASSET 1 abierta", "1.1.10"), viewModel.filas())

        viewModel.updateQuery("")
        assertEquals(antes, viewModel.filas())
    }

    @Test
    fun `sin coincidencias no queda ninguna fila`() {
        val viewModel = abrir(FakeAccountingService(plan))

        viewModel.updateQuery("inexistente")

        assertTrue(viewModel.uiState.value.rows.isEmpty())
    }

    @Test
    fun `abrir una cuenta muestra su detalle y cerrarlo conserva lo abierto`() {
        val viewModel = abrir(FakeAccountingService(plan))
        viewModel.toggleClassification("ASSET")
        viewModel.toggleAccount(activo.id)
        val fila = viewModel.uiState.value.rows.filterIsInstance<ChartRow.Account>().first { it.node.account == corriente }

        viewModel.openAccount(fila)
        assertEquals(fila, viewModel.uiState.value.selected)

        viewModel.closeAccount()
        assertNull(viewModel.uiState.value.selected)
        assertEquals("ASSET", viewModel.uiState.value.expandedType)
        assertEquals(setOf(activo.id), viewModel.uiState.value.expandedIds)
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
    fun `al cambiar de empresa limpia la busqueda y lo abierto y consulta la nueva`() {
        val service = FakeAccountingService(plan)
        val viewModel = abrir(service)
        viewModel.toggleClassification("ASSET")
        viewModel.toggleAccount(activo.id)
        viewModel.updateQuery("caja")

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