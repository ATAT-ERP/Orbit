package com.example.orbit.ui.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.CloudFileDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.CloudRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

// NEX-DOC-002 en Cloud: la empresa no es del usuario
const val NO_FILES_ACCESS_MESSAGE = "No tenés acceso a los archivos de esta empresa."

// Espera después de la última tecla antes de buscar
private const val SEARCH_DELAY_MS = 300L

sealed interface CloudUiState {
    data object Loading : CloudUiState
    data class Content(val files: List<CloudFileDto>) : CloudUiState
    // searched indica si la lista vacía es el resultado de una búsqueda
    data class Empty(val searched: Boolean) : CloudUiState
    data class Error(val message: String) : CloudUiState
}

sealed interface CloudDownload {
    data class Ready(val url: String, val fileName: String) : CloudDownload
    data class Failed(val message: String) : CloudDownload
}

class CloudViewModel(private val cloudRepository: CloudRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<CloudUiState>(CloudUiState.Loading)
    val uiState: StateFlow<CloudUiState> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _download = MutableSharedFlow<CloudDownload>(extraBufferCapacity = 1)
    val download: SharedFlow<CloudDownload> = _download.asSharedFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            ActiveCompany.current.filterNotNull().collect { company ->
                _query.value = ""
                loadFiles(company.id)
            }
        }
    }

    fun retry() {
        val company = ActiveCompany.current.value ?: return
        loadFiles(company.id)
    }

    // Cada tecla reemplaza la búsqueda pendiente: se consulta cuando se deja de escribir
    fun onQueryChange(text: String) {
        _query.value = text
        val company = ActiveCompany.current.value ?: return
        loadFiles(company.id, delayMillis = SEARCH_DELAY_MS)
    }

    fun clearQuery() {
        _query.value = ""
        retry()
    }

    fun downloadFile(file: CloudFileDto) {
        viewModelScope.launch {
            _download.emit(
                when (val result = cloudRepository.getDownloadUrl(file.id)) {
                    is NetworkResult.Success -> CloudDownload.Ready(
                        url = result.data.url,
                        fileName = file.originalName
                    )
                    is NetworkResult.Error -> CloudDownload.Failed(result.message)
                    is NetworkResult.Exception -> CloudDownload.Failed(
                        "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                    )
                }
            )
        }
    }

    private fun loadFiles(companyId: String, delayMillis: Long = 0) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(delayMillis)
            val search = _query.value.trim()
            _uiState.value = CloudUiState.Loading
            when (val result = cloudRepository.getFiles(companyId, search.ifEmpty { null })) {
                is NetworkResult.Success -> {
                    _uiState.value = if (result.data.isEmpty()) {
                        CloudUiState.Empty(searched = search.isNotEmpty())
                    } else {
                        CloudUiState.Content(result.data)
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.value = CloudUiState.Error(
                        if (result.code == "NEX-DOC-002") {
                            NO_FILES_ACCESS_MESSAGE
                        } else {
                            result.message
                        }
                    )
                }
                is NetworkResult.Exception -> {
                    _uiState.value = CloudUiState.Error(
                        "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                    )
                }
            }
        }
    }
}