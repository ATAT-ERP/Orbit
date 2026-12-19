package com.example.orbit.ui.cloud

import com.example.orbit.data.model.CloudFileDto
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.data.model.DownloadUrlDto
import com.example.orbit.data.network.CloudService
import com.example.orbit.data.repository.CloudRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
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
class CloudUploadViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val empresa = CompanyDto(
        id = "9964b55a-ef5a-4745-b4a5-9c4e053550a8",
        name = "Empresa de prueba"
    )

    private val pdf = SelectedFile(
        fileName = "factura.pdf",
        mimeType = "application/pdf",
        size = 4,
        content = "%PDF".toByteArray()
    )

    private val subido = CloudFileDto(
        id = "1034c0bb-3854-40b3-a47a-eedba97f6a83",
        name = "Factura de diciembre",
        originalName = "factura.pdf",
        mimeType = "application/pdf",
        size = 4,
        createdAt = "2026-12-13T11:30:00.000000Z"
    )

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

    @Test
    fun `sube el archivo a la empresa activa con el nombre elegido`() {
        val service = FakeUploadService(respuesta = { Response.success(201, subido) })
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.onNameChange("  Factura de diciembre  ")
        viewModel.upload()

        val envio = service.envios.single()
        assertEquals(empresa.id, envio.companyId)
        assertEquals("Factura de diciembre", envio.name)
        assertEquals("form-data; name=\"file\"; filename=\"factura.pdf\"", envio.disposition)
        assertEquals("application/pdf", envio.mimeType)
        assertEquals("%PDF", envio.content)
        assertTrue(viewModel.uiState.value.isUploaded)
        assertEquals("Empresa de prueba", viewModel.uiState.value.companyName)
    }

    @Test
    fun `sin nombre no lo envia y el backend usa el del archivo`() {
        val service = FakeUploadService(respuesta = { Response.success(201, subido) })
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.onNameChange("   ")
        viewModel.upload()

        assertNull(service.envios.single().name)
    }

    @Test
    fun `sin archivo pide elegir uno y no llama al backend`() {
        val service = FakeUploadService()
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.upload()

        assertEquals("Seleccioná un archivo para continuar.", viewModel.uiState.value.errorMessage)
        assertTrue(service.envios.isEmpty())
    }

    @Test
    fun `un archivo de mas de 6 MiB se rechaza al elegirlo`() {
        val viewModel = CloudUploadViewModel(CloudRepository(FakeUploadService()))

        viewModel.onFileSelected(
            SelectedFile("escaneo.pdf", "application/pdf", MAX_UPLOAD_SIZE_BYTES + 1, null)
        )

        assertNull(viewModel.uiState.value.file)
        assertEquals("El archivo no puede superar los 6 MiB.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `un nombre de mas de 255 caracteres se marca en el campo`() {
        val service = FakeUploadService()
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.onNameChange("a".repeat(256))
        viewModel.upload()

        assertEquals("Máximo 255 caracteres.", viewModel.uiState.value.nameError)
        assertTrue(service.envios.isEmpty())
    }

    @Test
    fun `un archivo rechazado muestra el motivo del backend`() {
        val cuerpo = """{"code":"NEX-DOC-001","message":"Los datos enviados no son válidos.",
            |"errors":{"file":["El tipo de archivo no está permitido."]}}""".trimMargin()
            .toResponseBody("application/json".toMediaType())
        val service = FakeUploadService(respuesta = { Response.error(400, cuerpo) })
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.upload()

        val state = viewModel.uiState.value
        assertEquals("El tipo de archivo no está permitido.", state.errorMessage)
        assertFalse(state.isUploading)
        assertFalse(state.isUploaded)
    }

    @Test
    fun `una empresa inactiva explica que no se puede subir`() {
        val cuerpo = """{"detail":"You do not have permission to perform this action."}"""
            .toResponseBody("application/json".toMediaType())
        val service = FakeUploadService(respuesta = { Response.error(403, cuerpo) })
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.upload()

        assertEquals(
            "No tenés permiso para subir documentos en esta compañía.",
            viewModel.uiState.value.errorMessage
        )
    }

    @Test
    fun `sin conexion se informa y se puede volver a intentar`() {
        var intentos = 0
        val service = FakeUploadService(respuesta = {
            intentos++
            if (intentos == 1) throw IOException("sin red") else Response.success(201, subido)
        })
        val viewModel = CloudUploadViewModel(CloudRepository(service))

        viewModel.onFileSelected(pdf)
        viewModel.upload()
        assertEquals(
            "No se pudo conectar. Revisá tu conexión e intentá de nuevo.",
            viewModel.uiState.value.errorMessage
        )

        viewModel.upload()
        assertTrue(viewModel.uiState.value.isUploaded)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    private class Envio(
        val companyId: String,
        val name: String?,
        val disposition: String?,
        val mimeType: String?,
        val content: String
    )

    private class FakeUploadService(
        private val respuesta: suspend () -> Response<CloudFileDto> = {
            error("No se esperaba una subida")
        }
    ) : CloudService {
        val envios = mutableListOf<Envio>()

        override suspend fun getFiles(companyId: String, query: String?): Response<List<CloudFileDto>> =
            error("La subida no lista archivos")

        override suspend fun getDownloadUrl(fileId: String): Response<DownloadUrlDto> =
            error("La subida no descarga archivos")

        override suspend fun uploadFile(
            companyId: RequestBody,
            file: MultipartBody.Part,
            name: RequestBody?
        ): Response<CloudFileDto> {
            envios += Envio(
                companyId = companyId.text(),
                name = name?.text(),
                disposition = file.headers?.get("Content-Disposition"),
                mimeType = file.body.contentType()?.toString(),
                content = file.body.text()
            )
            return respuesta()
        }

        private fun RequestBody.text(): String = Buffer().also { writeTo(it) }.readUtf8()
    }
}