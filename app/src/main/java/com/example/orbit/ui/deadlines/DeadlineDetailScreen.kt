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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
fun DeadlineDetailScreen(viewModel: DeadlineDetailViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    // Carga, error y detalle se reemplazan con un fundido corto
    AnimatedContent(
        targetState = uiState,
        modifier = Modifier.fillMaxSize(),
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

            is DeadlineDetailUiState.Content -> DetailContent(state)
        }
    }
}

@Composable
private fun DetailContent(state: DeadlineDetailUiState.Content) {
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
    }
}