package com.example.orbit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orbit.dto.DeadlineDto
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.SectionTitle
import com.example.orbit.ui.common.formatDate
import com.example.orbit.ui.deadlines.DeadlineStateBadge
import com.example.orbit.ui.deadlines.state
import com.example.orbit.ui.theme.StateCompletedBackground
import com.example.orbit.ui.theme.StateCompletedText

// Sección de vencimientos del inicio: aviso de atrasados, cantidades y los próximos
@Composable
fun HomeDeadlinesSection(
    state: HomeDeadlinesState,
    onRetry: () -> Unit,
    onOpenDeadlines: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Vencimientos", Modifier.weight(1f))
            TextButton(onClick = onOpenDeadlines) {
                Text("Ver vencimientos")
            }
        }
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            when (state) {
                is HomeDeadlinesState.Loading -> {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Cargando vencimientos...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is HomeDeadlinesState.Error -> {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ErrorMessage(state.message)
                        Button(onClick = onRetry, shape = RoundedCornerShape(8.dp)) {
                            Text("Reintentar")
                        }
                    }
                }

                is HomeDeadlinesState.Content -> SummaryContent(state.summary, onOpenDeadlines)
            }
        }
    }
}

@Composable
private fun SummaryContent(summary: DeadlinesSummary, onOpenDeadlines: () -> Unit) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OverdueBanner(summary.overdue, onOpenDeadlines)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Metric("Pendientes", summary.pending, Modifier.weight(1f))
            Metric("Próximos 7 días", summary.upcoming, Modifier.weight(1f))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Text(
            text = "Próximos vencimientos",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (summary.next.isEmpty()) {
            Text(
                text = "No hay vencimientos pendientes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            summary.next.forEach { deadline -> NextDeadlineRow(deadline, onOpenDeadlines) }
        }
    }
}

// Rojo con la cantidad de atrasados, o verde con "Todo al día"; abre Vencimientos, como en la web
@Composable
private fun OverdueBanner(overdue: Int, onClick: () -> Unit) {
    val hasOverdue = overdue > 0
    val textColor = if (hasOverdue) MaterialTheme.colorScheme.error else StateCompletedText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (hasOverdue) MaterialTheme.colorScheme.errorContainer else StateCompletedBackground)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (hasOverdue) Icons.Outlined.Warning else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = textColor
        )
        Column {
            Text(
                text = when {
                    !hasOverdue -> "Todo al día"
                    overdue == 1 -> "1 vencimiento atrasado"
                    else -> "$overdue vencimientos atrasados"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            if (hasOverdue) {
                Text(
                    text = "Requieren tu atención",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NextDeadlineRow(deadline: DeadlineDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deadline.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatDate(deadline.dueDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DeadlineStateBadge(deadline.state())
    }
}