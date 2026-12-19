package com.example.orbit.ui.deadlines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.ui.theme.StateCompletedBackground
import com.example.orbit.ui.theme.StateCompletedText
import com.example.orbit.ui.theme.StatePendingBackground
import com.example.orbit.ui.theme.StatePendingText
import com.example.orbit.ui.theme.StateSoonBackground
import com.example.orbit.ui.theme.StateSoonText

// Estados que se muestran en pantalla
enum class DeadlineState(val label: String, val pluralLabel: String) {
    PENDING("Pendiente", "Pendientes"),
    DUE_SOON("Próxima a vencer", "Próximas"),
    OVERDUE("Vencida", "Vencidas"),
    COMPLETED("Completada", "Completadas")
}

// Primero vencida o próxima, después pendiente o completada
fun DeadlineDto.state(): DeadlineState = when {
    overdue -> DeadlineState.OVERDUE
    dueSoon -> DeadlineState.DUE_SOON
    status == "completed" -> DeadlineState.COMPLETED
    else -> DeadlineState.PENDING
}

// Color de texto y de fondo de cada estado
@Composable
fun DeadlineState.colors(): Pair<Color, Color> = when (this) {
    DeadlineState.PENDING -> StatePendingText to StatePendingBackground
    DeadlineState.DUE_SOON -> StateSoonText to StateSoonBackground
    DeadlineState.OVERDUE -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
    DeadlineState.COMPLETED -> StateCompletedText to StateCompletedBackground
}

// Etiqueta con el nombre del estado
@Composable
fun DeadlineStateBadge(state: DeadlineState, modifier: Modifier = Modifier) {
    val (text, background) = state.colors()
    Text(
        text = state.label,
        modifier = modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = text
    )
}