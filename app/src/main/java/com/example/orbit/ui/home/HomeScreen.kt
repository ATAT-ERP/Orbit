package com.example.orbit.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.ui.accounting.AccountingLabels
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.IconBadge
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.SectionTitle
import com.example.orbit.ui.common.formatDate

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenCloud: () -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenJournalEntries: () -> Unit,
    onOpenChartOfAccounts: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenDeadlines: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val deadlinesState by viewModel.deadlinesState.collectAsState()

    // Cada vez que se muestra el inicio se actualizan los vencimientos
    LaunchedEffect(Unit) {
        viewModel.refreshDeadlines()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Carga, error y contenido se reemplazan con un fundido corto
        AnimatedContent(
            targetState = uiState,
            modifier = Modifier.fillMaxWidth(),
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "Panel"
        ) { state ->
            when (state) {
                is HomeUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is HomeUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ErrorMessage(state.message)
                        Button(
                            onClick = { viewModel.retry() },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }

                is HomeUiState.Content -> DashboardContent(state)
            }
        }

        HomeDeadlinesSection(
            state = deadlinesState,
            onRetry = viewModel::refreshDeadlines,
            onOpenDeadlines = onOpenDeadlines
        )

        // Los movimientos van después de los vencimientos, que son lo más urgente
        (uiState as? HomeUiState.Content)?.let { LatestEntries(it) }

        SectionTitle("Accesos rápidos")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAccess(label = "Archivos", icon = Icons.Outlined.Cloud, onClick = onOpenCloud)
            QuickAccess(label = "Comprobantes", icon = Icons.Outlined.Receipt, onClick = onOpenInvoices)
            QuickAccess(label = "Asientos contables", icon = Icons.Outlined.Description, onClick = onOpenJournalEntries)
            QuickAccess(label = "Plan de cuentas", icon = Icons.Outlined.AccountTree, onClick = onOpenChartOfAccounts)
            QuickAccess(label = "Reportes contables", icon = Icons.Outlined.BarChart, onClick = onOpenReports)
            QuickAccess(label = "Vencimientos", icon = Icons.Outlined.CalendarMonth, onClick = onOpenDeadlines)
        }
    }
}

@Composable
private fun DashboardContent(state: HomeUiState.Content) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconBadge(Icons.Outlined.Business)
                Column {
                    Text(
                        text = "Empresa activa",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = state.companyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "Asientos",
                value = state.journalEntryCount.toString(),
                icon = Icons.Outlined.Description,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Comprobantes",
                value = state.invoiceCount?.toString() ?: "No disponible",
                icon = Icons.Outlined.Receipt,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LatestEntries(state: HomeUiState.Content) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Últimos movimientos")
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            if (state.latestEntries.isEmpty()) {
                Text(
                    text = "Todavía no hay movimientos contables.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.latestEntries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                    ListItem(
                        headlineContent = { Text(entry.description) },
                        supportingContent = {
                            Text("N° ${entry.number} · ${formatDate(entry.accountingDate)}")
                        },
                        trailingContent = {
                            Text(
                                text = AccountingLabels.status(entry.status),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    PanelCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconBadge(icon)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// Acceso a una sección: ícono, nombre y flecha
@Composable
private fun QuickAccess(label: String, icon: ImageVector, onClick: () -> Unit) {
    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(icon)
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}