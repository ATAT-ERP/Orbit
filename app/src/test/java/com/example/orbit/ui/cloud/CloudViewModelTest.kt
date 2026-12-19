package com.example.orbit.ui.cloud

import com.example.orbit.data.model.CloudFileDto
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.DownloadUrlDto
import com.example.orbit.data.network.CloudService
import com.example.orbit.data.repository.CloudRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CloudViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val empresa = CompanyDto(
        id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8",
        name = "Empresa de prueba"
    )

    private val otraEmpresa = CompanyDto(
        id = "3f2a18c6-5d71-4c02-9b44-7e1d6a0c8b35",
        name = "Segunda"
    )

    private val archivo = CloudFileDto(
        id = "1034c0bb-3854-40b3-a47a-eedba97f6a83",
        name = "Nietzsche - temas generales",
        originalName = "Nietzsche.pdf",
        mimeType = "application/pdf",
        size = 3081,
        createdAt = "2026-10-29T04:51:33.645669Z"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        ActiveCompany.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun `con una empresa elegida lista sus archivos`() {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)

        val viewModel = CloudViewModel(CloudRepository(service))

        val state = viewModel.uiState.value as CloudUiState.Content
        assertEquals(listOf(archivo), state.files)
        assertEquals(listOf(empresa.id), service.consultas)
    }

    @Test
    fun `una empresa sin archivos queda en el estado vacio`() {
        ActiveCompany.select(empresa)

        val viewModel = CloudViewModel(CloudRepository(FakeCloudService()))

        assertTrue(viewModel.uiState.value is CloudUiState.Empty)
    }

    @Test
    fun `un acceso no autorizado se explica en lugar de hablar de documentos`() {
        val cuerpo = """{"code":"NEX-DOC-002","message":"Documento no encontrado."}"""
            .toResponseBody("application/json".toMediaType())
        val service = FakeCloudService(respuestaListado = { _, _ -> Response.error(404, cuerpo) })
        ActiveCompany.select(empresa)

        val viewModel = CloudViewModel(CloudRepository(service))

        val state = viewModel.uiState.value as CloudUiState.Error
        assertEquals("No tenés acceso a los archivos de esta empresa.", state.message)
    }

    @Test
    fun `al cambiar de empresa pide los archivos de la nueva`() {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))

        ActiveCompany.select(otraEmpresa)

        assertEquals(listOf(empresa.id, otraEmpresa.id), service.consultas)
        assertTrue(viewModel.uiState.value is CloudUiState.Empty)
    }

    @Test
    fun `la busqueda se envia cuando se deja de escribir`() = runTest(dispatcher) {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))

        viewModel.onQueryChange("Nie")
        viewModel.onQueryChange("Nietzsche ")
        advanceTimeBy(299)
        assertEquals(listOf<String?>(null), service.busquedas)

        advanceUntilIdle()

        assertEquals(listOf(null, "Nietzsche"), service.busquedas)
        assertEquals(listOf(archivo), (viewModel.uiState.value as CloudUiState.Content).files)
    }

    @Test
    fun `una busqueda sin coincidencias muestra el vacio de la busqueda`() = runTest(dispatcher) {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))

        viewModel.onQueryChange("balance")
        advanceUntilIdle()

        assertEquals(CloudUiState.Empty(searched = true), viewModel.uiState.value)
    }

    @Test
    fun `limpiar la busqueda vuelve a listar todos los archivos`() = runTest(dispatcher) {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))
        viewModel.onQueryChange("balance")
        advanceUntilIdle()

        viewModel.clearQuery()

        assertEquals("", viewModel.query.value)
        assertEquals(listOf(null, "balance", null), service.busquedas)
        assertTrue(viewModel.uiState.value is CloudUiState.Content)
    }

    @Test
    fun `al cambiar de empresa se borra la busqueda`() = runTest(dispatcher) {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))
        viewModel.onQueryChange("Nietzsche")
        advanceUntilIdle()

        ActiveCompany.select(otraEmpresa)

        assertEquals("", viewModel.query.value)
        assertEquals(listOf(null, "Nietzsche", null), service.busquedas)
    }

    @Test
    fun `descargar entrega la url firmada con el nombre original`() = runTest(dispatcher) {
        val service = FakeCloudService(mapOf(empresa.id to listOf(archivo)))
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))

        val eventos = mutableListOf<CloudDownload>()
        val suscripcion = launch { viewModel.download.toList(eventos) }

        viewModel.downloadFile(archivo)

        assertEquals(
            CloudDownload.Ready("https://storage.example/firmada", "Nietzsche.pdf"),
            eventos.single()
        )
        assertEquals(listOf(archivo.id), service.descargas)
        suscripcion.cancel()
    }

    @Test
    fun `si falla la red al descargar se informa el problema`() = runTest(dispatcher) {
        val service = FakeCloudService(
            mapOf(empresa.id to listOf(archivo)),
            respuestaDescarga = { throw IOException("sin red") }
        )
        ActiveCompany.select(empresa)
        val viewModel = CloudViewModel(CloudRepository(service))

        val eventos = mutableListOf<CloudDownload>()
        val suscripcion = launch { viewModel.download.toList(eventos) }

        viewModel.downloadFile(archivo)

        assertEquals(
            CloudDownload.Failed("No se pudo conectar. Revisá tu conexión e intentá de nuevo."),
            eventos.single()
        )
        suscripcion.cancel()
    }

    private class FakeCloudService(
        private val archivos: Map<String, List<CloudFileDto>> = emptyMap(),
        // Imita el filtro q de NexusBack: busca en el nombre y el nombre original
        private val respuestaListado: (String, String?) -> Response<List<CloudFileDto>> = { companyId, query ->
            Response.success(
                archivos[companyId].orEmpty().filter { file ->
                    query == null ||
                        file.name.contains(query, ignoreCase = true) ||
                        file.originalName.contains(query, ignoreCase = true)
                }
            )
        },
        private val respuestaDescarga: suspend () -> Response<DownloadUrlDto> = {
            Response.success(DownloadUrlDto("https://storage.example/firmada"))
        }
    ) : CloudService {
        val consultas = mutableListOf<String>()
        val busquedas = mutableListOf<String?>()
        val descargas = mutableListOf<String>()

        override suspend fun getFiles(companyId: String, query: String?): Response<List<CloudFileDto>> {
            consultas += companyId
            busquedas += query
            return respuestaListado(companyId, query)
        }

        override suspend fun getDownloadUrl(fileId: String): Response<DownloadUrlDto> {
            descargas += fileId
            return respuestaDescarga()
        }

        override suspend fun uploadFile(
            companyId: RequestBody,
            file: MultipartBody.Part,
            name: RequestBody?
        ): Response<CloudFileDto> = error("La lista no sube archivos")
    }
}