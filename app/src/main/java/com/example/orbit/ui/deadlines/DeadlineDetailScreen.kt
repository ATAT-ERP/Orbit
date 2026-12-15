package com.example.orbit.ui.deadlines

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.SectionTitle
import com.example.orbit.ui.common.formatDate
import com.example.orbit.ui.common.formatDateTime

@Composable
fun DeadlineDetailScreen(
    viewModel: DeadlineDetailViewModel,
    onCompleted: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.completed.collect {
            onCompleted()
            snackbarHostState.showSnackbar("Tarea completada.")
        }
    }

    // El Scaffold se mantiene para el aviso de tarea completada
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        // Carga, error y detalle se reemplazan con un fundido corto
        AnimatedContent(
            targetState = uiState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "Detalle del vencimiento"
        ) { state ->
            when (state) {
                is DeadlineDetailUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is DeadlineDetailUiState.Error -> {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ErrorMessage(state.message)
                        Button(
                            onClick = { viewModel.retry() },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }

                is DeadlineDetailUiState.Content -> DetailContent(state, viewModel::complete)
            }
        }
    }
}

@Composable
private fun DetailContent(state: DeadlineDetailUiState.Content, onComplete: () -> Unit) {
    val deadline = state.deadline

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = deadline.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        DeadlineStateBadge(deadline.state())
                    }
                    FieldRows(
                        "Vencimiento" to formatDate(deadline.dueDate),
                        "Período" to (deadline.period?.takeIf { it.isNotBlank() } ?: "—"),
                        "Compañía" to state.companyName,
                        "Registrado" to formatDateTime(deadline.createdAt),
                        "Última modificación" to formatDateTime(deadline.updatedAt)
                    )
                }
            }
        }

        item { SectionTitle("Observaciones", Modifier.padding(top = 4.dp)) }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = deadline.notes?.takeIf { it.isNotBlank() } ?: "Sin observaciones.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (deadline.notes.isNullOrBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        // Solo una tarea pendiente (aunque esté vencida o próxima) se puede completar
        if (deadline.status == "pending") {
            item { CompleteAction(state, onComplete) }
        }
    }
}

// Botón para completar, con confirmación antes de enviar
@Composable
private fun CompleteAction(state: DeadlineDetailUiState.Content, onComplete: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.actionError?.let { ErrorMessage(it) }
        Button(
            onClick = { confirming = true },
            enabled = !state.isCompleting,
            shape = RoundedCornerShape(8.dp)
        ) {
            if (state.isCompleting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text("Completando...", modifier = Modifier.padding(start = 8.dp))
            } else {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Completar vencimiento", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Completar vencimiento") },
            text = { Text("¿Querés marcar \"${state.deadline.name}\" como completada?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onComplete()
                    }
                ) {
                    Text("Completar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}