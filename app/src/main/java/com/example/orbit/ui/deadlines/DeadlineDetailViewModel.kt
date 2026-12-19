package com.example.orbit.ui.deadlines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.data.network.NetworkResult
import com.example.orbit.data.repository.DeadlineRepository
import com.example.orbit.data.session.ActiveCompany
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeadlineDetailUiState {
    data object Loading : DeadlineDetailUiState
    data class Content(
        val deadline: DeadlineDto,
        val companyName: String,
        val isCompleting: Boolean = false,
        val actionError: String? = null
    ) : DeadlineDetailUiState
    data class Error(val message: String) : DeadlineDetailUiState
}

class DeadlineDetailViewModel(
    private val deadlineRepository: DeadlineRepository,
    private val deadlineId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeadlineDetailUiState>(DeadlineDetailUiState.Loading)
    val uiState: StateFlow<DeadlineDetailUiState> = _uiState.asStateFlow()

    // Avisa a la pantalla que se completó, para mostrar el aviso y actualizar la lista
    private val _completed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val completed: SharedFlow<Unit> = _completed.asSharedFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    // Solo una tarea pendiente se puede completar; mientras se guarda no se envía otra vez
    fun complete() {
        val current = _uiState.value as? DeadlineDetailUiState.Content ?: return
        if (current.isCompleting || current.deadline.status != "pending") return
        _uiState.value = current.copy(isCompleting = true, actionError = null)
        viewModelScope.launch {
            when (val result = deadlineRepository.completeDeadline(deadlineId)) {
                is NetworkResult.Success -> {
                    _uiState.value = current.copy(deadline = result.data, actionError = null)
                    _completed.emit(Unit)
                }
                is NetworkResult.Error -> _uiState.value = current.copy(
                    actionError = when (result.httpCode) {
                        403 -> "No tenés permiso para modificar esta tarea o su compañía está inactiva."
                        404 -> "No se encontró la tarea o ya no tenés acceso a ella."
                        else -> "No se pudo actualizar el estado de la tarea."
                    }
                )
                is NetworkResult.Exception -> _uiState.value = current.copy(
                    actionError = "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }

    private fun load() {
        _uiState.value = DeadlineDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = deadlineRepository.getDeadline(deadlineId)) {
                is NetworkResult.Success -> DeadlineDetailUiState.Content(
                    deadline = result.data,
                    companyName = ActiveCompany.current.value
                        ?.takeIf { it.id == result.data.company }
                        ?.name ?: result.data.company
                )
                is NetworkResult.Error -> DeadlineDetailUiState.Error(
                    if (result.httpCode == 404) {
                        "No se encontró la tarea o ya no tenés acceso a ella."
                    } else {
                        "No se pudo cargar el vencimiento. Intentá nuevamente."
                    }
                )
                is NetworkResult.Exception -> DeadlineDetailUiState.Error(
                    "No se pudo conectar. Revisá tu conexión e intentá de nuevo."
                )
            }
        }
    }
}