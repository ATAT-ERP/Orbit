package com.example.orbit.ui.deadlines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.orbit.dto.ActiveCompany
import com.example.orbit.dto.DeadlineDto
import com.example.orbit.dto.DeadlineRepository
import com.example.orbit.dto.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeadlineDetailUiState {
    data object Loading : DeadlineDetailUiState
    data class Content(val deadline: DeadlineDto, val companyName: String) : DeadlineDetailUiState
    data class Error(val message: String) : DeadlineDetailUiState
}

class DeadlineDetailViewModel(
    private val deadlineRepository: DeadlineRepository,
    private val deadlineId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeadlineDetailUiState>(DeadlineDetailUiState.Loading)
    val uiState: StateFlow<DeadlineDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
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