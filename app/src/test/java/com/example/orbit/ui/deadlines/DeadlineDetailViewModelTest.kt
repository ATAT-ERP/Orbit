package com.example.orbit.ui.deadlines

import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.model.DeadlineStatusDto
import com.example.orbit.data.network.DeadlineService
import com.example.orbit.data.repository.DeadlineRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DeadlineDetailViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val detalle = vencimiento("a1", "IVA", "2026-12-15", period = "Noviembre 2026", notes = "Pedir comprobantes")
    private val completado = detalle.copy(status = "completed")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        ActiveCompany.select(empresa)
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    private fun DeadlineDetailViewModel.contenido() = uiState.value as DeadlineDetailUiState.Content

    @Test
    fun `muestra el vencimiento pedido con el nombre de la empresa activa`() {
        val service = FakeDetailService({ Response.success(detalle) })

        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")

        assertEquals(listOf("a1"), service.pedidos)
        assertEquals(
            DeadlineDetailUiState.Content(detalle, "Empresa de prueba"),
            viewModel.uiState.value
        )
    }

    @Test
    fun `un vencimiento inexistente o ajeno se explica`() {
        val cuerpo = """{"detail":"No encontrado."}""".toResponseBody("application/json".toMediaType())

        val viewModel = DeadlineDetailViewModel(
            DeadlineRepository(FakeDetailService({ Response.error(404, cuerpo) })),
            "a1"
        )

        assertEquals(
            DeadlineDetailUiState.Error("No se encontró la tarea o ya no tenés acceso a ella."),
            viewModel.uiState.value
        )
    }

    @Test
    fun `sin conexion se puede reintentar`() {
        var conectado = false
        val service = FakeDetailService({
            if (!conectado) throw IOException("sin red")
            Response.success(detalle)
        })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")
        assertEquals(
            DeadlineDetailUiState.Error("No se pudo conectar. Revisá tu conexión e intentá de nuevo."),
            viewModel.uiState.value
        )

        conectado = true
        viewModel.retry()

        assertEquals(DeadlineDetailUiState.Content(detalle, "Empresa de prueba"), viewModel.uiState.value)
    }

    @Test
    fun `completar envia el estado y muestra la tarea completada`() = runTest(dispatcher) {
        val service = FakeDetailService({ Response.success(detalle) }, { Response.success(completado) })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")
        val avisos = mutableListOf<Unit>()
        val suscripcion = launch { viewModel.completed.toList(avisos) }

        viewModel.complete()

        assertEquals(listOf("a1" to DeadlineStatusDto("completed")), service.cambios)
        assertEquals(DeadlineDetailUiState.Content(completado, "Empresa de prueba"), viewModel.uiState.value)
        assertEquals(1, avisos.size)
        suscripcion.cancel()
    }

    @Test
    fun `una tarea ya completada no se vuelve a enviar`() {
        val service = FakeDetailService({ Response.success(completado) })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")

        viewModel.complete()

        assertTrue(service.cambios.isEmpty())
    }

    @Test
    fun `mientras se guarda no se envia otra vez`() {
        val respuesta = CompletableDeferred<Response<DeadlineDto>>()
        val service = FakeDetailService({ Response.success(detalle) }, { respuesta.await() })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")

        viewModel.complete()
        assertTrue(viewModel.contenido().isCompleting)
        viewModel.complete()
        respuesta.complete(Response.success(completado))

        assertEquals(1, service.cambios.size)
        assertEquals(false, viewModel.contenido().isCompleting)
    }

    @Test
    fun `si el backend rechaza el cambio la tarea queda como estaba`() {
        val cuerpo = """{"detail":"Forbidden"}""".toResponseBody("application/json".toMediaType())
        val service = FakeDetailService({ Response.success(detalle) }, { Response.error(403, cuerpo) })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")

        viewModel.complete()

        assertEquals("pending", viewModel.contenido().deadline.status)
        assertEquals(
            "No tenés permiso para modificar esta tarea o su compañía está inactiva.",
            viewModel.contenido().actionError
        )
    }

    @Test
    fun `sin conexion al completar se informa y se puede volver a intentar`() {
        var conectado = false
        val service = FakeDetailService({ Response.success(detalle) }, {
            if (!conectado) throw IOException("sin red")
            Response.success(completado)
        })
        val viewModel = DeadlineDetailViewModel(DeadlineRepository(service), "a1")
        viewModel.complete()
        assertEquals(
            "No se pudo conectar. Revisá tu conexión e intentá de nuevo.",
            viewModel.contenido().actionError
        )

        conectado = true
        viewModel.complete()

        assertEquals(DeadlineDetailUiState.Content(completado, "Empresa de prueba"), viewModel.uiState.value)
    }

    private class FakeDetailService(
        private val respuesta: () -> Response<DeadlineDto>,
        private val respuestaCambio: suspend () -> Response<DeadlineDto> = { error("No se esperaba un cambio") }
    ) : DeadlineService {
        val pedidos = mutableListOf<String>()
        val cambios = mutableListOf<Pair<String, DeadlineStatusDto>>()

        override suspend fun getDeadlines(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<DeadlineDto>> = error("El detalle no consulta la lista")

        override suspend fun getDeadline(deadlineId: String): Response<DeadlineDto> {
            pedidos += deadlineId
            return respuesta()
        }

        override suspend fun updateStatus(deadlineId: String, body: DeadlineStatusDto): Response<DeadlineDto> {
            cambios += deadlineId to body
            return respuestaCambio()
        }
    }
}