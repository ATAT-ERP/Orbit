package com.example.orbit.ui.deadlines

import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.DeadlineStatusDto
import com.example.orbit.data.network.DeadlineService
import com.example.orbit.data.repository.DeadlineRepository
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
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DeadlinesViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val otraEmpresa = CompanyDto(id = "3f2a18c6-5d71-4c02-9b44-7e1d6a0c8b35", name = "Segunda")

    private val vencida = vencimiento("a1", "IVA", "2026-12-01", overdue = true)
    private val proxima = vencimiento("a2", "Ingresos brutos", "2026-12-15", dueSoon = true)
    private val pendiente = vencimiento("a3", "Ganancias", "2026-12-15")
    private val completada = vencimiento("a4", "Monotributo", "2026-12-20", status = "completed")
    private val todos = listOf(vencida, proxima, pendiente, completada)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun abrir(service: FakeDeadlineService): DeadlinesViewModel {
        ActiveCompany.select(empresa)
        return DeadlinesViewModel(DeadlineRepository(service))
    }

    private fun DeadlinesViewModel.dias(): List<Pair<String, List<String>>> =
        (uiState.value.result as DeadlinesResult.Content).days.map { day ->
            day.date to day.deadlines.map { it.id }
        }

    @Test
    fun `al abrir consulta la empresa activa y agrupa por dia en orden cronologico`() {
        val service = FakeDeadlineService(todos)

        val viewModel = abrir(service)

        assertEquals(listOf(Consulta()), service.consultas)
        assertEquals(
            listOf(
                "2026-12-01" to listOf("a1"),
                "2026-12-15" to listOf("a2", "a3"),
                "2026-12-20" to listOf("a4")
            ),
            viewModel.dias()
        )
    }

    @Test
    fun `los contadores separan los cuatro estados con las marcas del backend`() {
        val viewModel = abrir(FakeDeadlineService(todos))

        assertEquals(
            mapOf(
                DeadlineState.OVERDUE to 1,
                DeadlineState.DUE_SOON to 1,
                DeadlineState.PENDING to 1,
                DeadlineState.COMPLETED to 1
            ),
            viewModel.uiState.value.counts
        )
    }

    @Test
    fun `el estado filtra la lista pero los contadores siguen mostrando todo`() {
        val viewModel = abrir(FakeDeadlineService(todos))

        viewModel.updateFilters { it.copy(state = DeadlineState.PENDING) }
        viewModel.search()

        assertEquals(listOf("2026-12-15" to listOf("a3")), viewModel.dias())
        assertEquals(4, viewModel.uiState.value.counts.values.sum())
    }

    @Test
    fun `buscar envia las fechas al backend`() {
        val service = FakeDeadlineService(todos)
        val viewModel = abrir(service)

        viewModel.updateFilters {
            it.copy(dateFrom = LocalDate.of(2026, 12, 1), dateTo = LocalDate.of(2026, 12, 31))
        }
        assertEquals(1, service.consultas.size)
        viewModel.search()

        assertEquals(Consulta(dateFrom = "2026-12-01", dateTo = "2026-12-31"), service.consultas.last())
    }

    @Test
    fun `sin resultados distingue si se buscaba con filtros`() {
        val viewModel = abrir(FakeDeadlineService(listOf(completada)))

        viewModel.updateFilters { it.copy(state = DeadlineState.OVERDUE) }
        viewModel.search()
        assertEquals(DeadlinesResult.Empty(filtered = true), viewModel.uiState.value.result)

        val sinVencimientos = DeadlinesViewModel(DeadlineRepository(FakeDeadlineService(emptyList())))
        assertEquals(DeadlinesResult.Empty(filtered = false), sinVencimientos.uiState.value.result)
    }

    @Test
    fun `limpiar filtros vuelve a consultar sin fechas y muestra todo`() {
        val service = FakeDeadlineService(todos)
        val viewModel = abrir(service)
        viewModel.updateFilters {
            it.copy(state = DeadlineState.COMPLETED, dateFrom = LocalDate.of(2026, 12, 20))
        }
        viewModel.search()

        viewModel.clearFilters()

        assertEquals(DeadlineFilters(), viewModel.uiState.value.filters)
        assertEquals(Consulta(), service.consultas.last())
        assertEquals(3, viewModel.dias().size)
    }

    @Test
    fun `recargar despues de completar conserva los filtros`() {
        val service = FakeDeadlineService(todos)
        val viewModel = abrir(service)
        viewModel.updateFilters {
            it.copy(state = DeadlineState.DUE_SOON, dateFrom = LocalDate.of(2026, 12, 1))
        }
        viewModel.search()

        viewModel.retry()

        assertEquals(Consulta(dateFrom = "2026-12-01"), service.consultas.last())
        assertEquals(listOf("2026-12-15" to listOf("a2")), viewModel.dias())
    }

    @Test
    fun `la consulta sin fechas incluye hoy y conserva los estados devueltos por el servidor`() {
        val service = FakeDeadlineService(listOf(
            vencimiento("ayer", "Ayer", "2026-12-19", overdue = true),
            vencimiento("hoy", "Hoy", "2026-12-20", dueSoon = true),
            vencimiento("manana", "Mañana", "2026-12-21", dueSoon = true),
            vencimiento("futuro", "Futuro", "2027-01-20"),
            vencimiento("completado", "Completado", "2027-01-21", status = "completed")
        ))

        val viewModel = abrir(service)

        assertEquals(Consulta(), service.consultas.single())
        assertEquals(listOf("ayer", "hoy", "manana", "futuro", "completado"),
            viewModel.dias().flatMap { it.second })
        assertEquals(1, viewModel.uiState.value.counts[DeadlineState.OVERDUE])
        assertEquals(2, viewModel.uiState.value.counts[DeadlineState.DUE_SOON])
        assertEquals(1, viewModel.uiState.value.counts[DeadlineState.COMPLETED])
    }

    @Test
    fun `buscar nuevamente refleja altas ediciones y bajas recibidas del servidor`() {
        var datos = listOf(vencimiento("1", "Original", "2026-12-20"))
        val service = FakeDeadlineService(respuesta = { Response.success(datos) })
        val viewModel = abrir(service)

        datos = listOf(vencimiento("2", "Nuevo", "2026-12-20", dueSoon = true),
            vencimiento("1", "Editado", "2026-12-21"))
        viewModel.search()
        assertEquals(listOf("2026-12-20" to listOf("2"), "2026-12-21" to listOf("1")), viewModel.dias())
        val content = viewModel.uiState.value.result as DeadlinesResult.Content
        assertEquals("Editado", content.days.last().deadlines.single().name)

        datos = emptyList()
        viewModel.search()
        assertEquals(DeadlinesResult.Empty(filtered = false), viewModel.uiState.value.result)
    }

    @Test
    fun `un rango invertido muestra el aviso de fechas`() {
        val cuerpo = """{"due_date_to":["La fecha final debe ser igual o posterior a la inicial."]}"""
            .toResponseBody("application/json".toMediaType())

        val viewModel = abrir(FakeDeadlineService(respuesta = { Response.error(400, cuerpo) }))

        assertEquals(
            DeadlinesResult.Error("La fecha final debe ser igual o posterior a la inicial."),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun `sin conexion se informa el problema`() {
        val viewModel = abrir(FakeDeadlineService(respuesta = { throw IOException("sin red") }))

        assertEquals(
            DeadlinesResult.Error("No se pudo conectar. Revisá tu conexión e intentá de nuevo."),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun `al cambiar de empresa se borran los filtros y se consulta la nueva`() {
        val service = FakeDeadlineService(todos)
        val viewModel = abrir(service)
        viewModel.updateFilters { it.copy(state = DeadlineState.OVERDUE) }
        viewModel.search()

        ActiveCompany.select(otraEmpresa)

        assertEquals(DeadlineFilters(), viewModel.uiState.value.filters)
        assertEquals(Consulta(companyId = otraEmpresa.id), service.consultas.last())
    }

    private data class Consulta(
        val companyId: String = "9964b55a-ef5a-4745-b4a5-9c4e053550a8",
        val dateFrom: String? = null,
        val dateTo: String? = null
    )

    private class FakeDeadlineService(
        private val vencimientos: List<DeadlineDto> = emptyList(),
        private val respuesta: () -> Response<List<DeadlineDto>> = { Response.success(vencimientos) }
    ) : DeadlineService {
        val consultas = mutableListOf<Consulta>()

        override suspend fun getDeadlines(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<DeadlineDto>> {
            consultas += Consulta(companyId, dateFrom, dateTo)
            return respuesta()
        }

        override suspend fun getDeadline(deadlineId: String): Response<DeadlineDto> =
            error("La lista no consulta el detalle")

        override suspend fun updateStatus(deadlineId: String, body: DeadlineStatusDto): Response<DeadlineDto> =
            error("La lista no completa vencimientos")
    }
}

// También se usa en DeadlineDetailViewModelTest
internal fun vencimiento(
    id: String,
    name: String,
    dueDate: String,
    status: String = "pending",
    overdue: Boolean = false,
    dueSoon: Boolean = false,
    company: String = "9964b55a-ef5a-4745-b4a5-9c4e053550a8",
    period: String? = null,
    notes: String? = null
) = DeadlineDto(
    id = id,
    company = company,
    name = name,
    period = period,
    dueDate = dueDate,
    status = status,
    notes = notes,
    createdAt = "2026-12-01T12:00:00Z",
    updatedAt = "2026-12-02T12:00:00Z",
    overdue = overdue,
    dueSoon = dueSoon
)
