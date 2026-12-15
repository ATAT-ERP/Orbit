package com.example.orbit.ui.deadlines

import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.CompanyDto
import com.example.orbit.dto.DeadlineDto
import com.example.orbit.dto.DeadlineRepository
import com.example.orbit.dto.DeadlineService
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

@OptIn(ExperimentalCoroutinesApi::class)
class DeadlineDetailViewModelTest {

    private val empresa = CompanyDto(id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8", name = "Empresa de prueba")
    private val detalle = vencimiento("a1", "IVA", "2026-12-15", period = "Noviembre 2026", notes = "Pedir comprobantes")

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

    private class FakeDetailService(
        private val respuesta: () -> Response<DeadlineDto>
    ) : DeadlineService {
        val pedidos = mutableListOf<String>()

        override suspend fun getDeadlines(
            companyId: String,
            dateFrom: String?,
            dateTo: String?
        ): Response<List<DeadlineDto>> = error("El detalle no consulta la lista")

        override suspend fun getDeadline(deadlineId: String): Response<DeadlineDto> {
            pedidos += deadlineId
            return respuesta()
        }
    }
}