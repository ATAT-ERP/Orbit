package com.example.orbit.ui.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.CloudRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Límite por archivo de NexusBack (6 MiB)
const val MAX_UPLOAD_SIZE_BYTES = 6L * 1024 * 1024

private const val NAME_MAX_LENGTH = 255
private const val CONNECTION_ERROR = "No se pudo conectar. Revisá tu conexión e intentá de nuevo."

// Archivo elegido en el selector; content es nulo si no se leyó por superar el límite
class SelectedFile(
    val fileName: String,
    val mimeType: String,
    val size: Long,
    val content: ByteArray?
)

data class CloudUploadUiState(
    val companyName: String? = null,
    val file: SelectedFile? = null,
    val name: String = "",
    val nameError: String? = null,
    val isUploading: Boolean = false,
    val errorMessage: String? = null,
    val isUploaded: Boolean = false
)

class CloudUploadViewModel(private val cloudRepository: CloudRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CloudUploadUiState())
    val uiState: StateFlow<CloudUploadUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ActiveCompany.current.collect { company ->
                _uiState.update { it.copy(companyName = company?.name) }
            }
        }
    }

    fun onFileSelected(file: SelectedFile) {
        if (_uiState.value.isUploading) return
        if (file.size > MAX_UPLOAD_SIZE_BYTES || file.content == null) {
            _uiState.update {
                it.copy(file = null, errorMessage = "El archivo no puede superar los 6 MiB.")
            }
            return
        }
        _uiState.update { it.copy(file = file, errorMessage = null) }
    }

    fun onFileReadError() {
        _uiState.update {
            it.copy(file = null, errorMessage = "No se pudo leer el archivo. Intentá nuevamente.")
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun upload() {
        val current = _uiState.value
        if (current.isUploading) return

        val company = ActiveCompany.current.value
        if (company == null) {
            _uiState.update {
                it.copy(errorMessage = "Seleccioná una compañía antes de subir un documento.")
            }
            return
        }
        val file = current.file
        val content = file?.content
        if (file == null || content == null) {
            _uiState.update { it.copy(errorMessage = "Seleccioná un archivo para continuar.") }
            return
        }
        val name = current.name.trim()
        if (name.length > NAME_MAX_LENGTH) {
            _uiState.update { it.copy(nameError = "Máximo $NAME_MAX_LENGTH caracteres.") }
            return
        }

        _uiState.update { it.copy(isUploading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = cloudRepository.uploadFile(
                companyId = company.id,
                fileName = file.fileName,
                mimeType = file.mimeType,
                content = content,
                name = name.ifEmpty { null }
            )
            _uiState.update {
                when (result) {
                    is NetworkResult.Success -> it.copy(isUploading = false, isUploaded = true)
                    is NetworkResult.Error -> it.copy(
                        isUploading = false,
                        errorMessage = uploadErrorMessage(result)
                    )
                    is NetworkResult.Exception -> it.copy(
                        isUploading = false,
                        errorMessage = CONNECTION_ERROR
                    )
                }
            }
        }
    }

    // NEX-DOC-001 trae el motivo por campo (tipo, tamaño, archivo vacío); se muestra el primero
    private fun uploadErrorMessage(error: NetworkResult.Error): String = when {
        error.code == "NEX-DOC-001" ->
            error.errors?.values?.flatten()?.firstOrNull() ?: error.message
        error.code == "NEX-DOC-002" -> NO_FILES_ACCESS_MESSAGE
        error.httpCode == 403 -> "No tenés permiso para subir documentos en esta compañía."
        error.code == "UNKNOWN_ERROR" -> "No se pudo cargar el documento. Intentá nuevamente."
        else -> error.message
    }
}