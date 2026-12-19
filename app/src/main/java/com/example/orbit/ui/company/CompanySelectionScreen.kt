package com.example.orbit.ui.company

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.R
import com.example.orbit.data.model.CompanyDto
import com.example.orbit.ui.common.ErrorMessage
import com.example.orbit.ui.common.IconBadge
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.theme.NavigationTextMuted
import com.example.orbit.ui.theme.TextPrimary

@Composable
fun CompanySelectionScreen(
    viewModel: CompanySelectionViewModel,
    onCompanySelected: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    // La tarjeta entra igual que la del login
    val cardVisible = remember { MutableTransitionState(false).apply { targetState = true } }
    val cardOffset = with(LocalDensity.current) { 10.dp.roundToPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        // Franja oscura de fondo, con el color del menú lateral; la tarjeta queda encima
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(TextPrimary)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            BrandHeader()

            Spacer(modifier = Modifier.height(28.dp))

            AnimatedVisibility(
                visibleState = cardVisible,
                enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { cardOffset }
            ) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "Elegí una empresa",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Seleccioná la empresa con la que vas a trabajar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        when (val state = uiState) {
                            is CompanySelectionUiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            is CompanySelectionUiState.Empty -> {
                                Text(
                                    text = "No tenés empresas asignadas todavía.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            is CompanySelectionUiState.Error -> {
                                ErrorMessage(state.message)
                                Button(
                                    onClick = { viewModel.loadCompanies() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Reintentar")
                                }
                            }

                            is CompanySelectionUiState.Content -> {
                                val count = state.companies.size
                                Text(
                                    text = "$count ${if (count == 1) "empresa" else "empresas"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.companies.forEach { company ->
                                        CompanyRow(company) {
                                            viewModel.selectCompany(company)
                                            onCompanySelected()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Logo y nombre de la app sobre la franja oscura
@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.logo_atat),
            contentDescription = null,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = "A.T.A.T. ERP",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Gestión clara para tu empresa",
                style = MaterialTheme.typography.bodyMedium,
                color = NavigationTextMuted
            )
        }
    }
}

// Fila de una empresa: nombre, razón social, tipo, ciudad y CUIT, con la flecha a la derecha
@Composable
private fun CompanyRow(company: CompanyDto, onClick: () -> Unit) {
    val details = listOfNotNull(companyType(company.type), company.addressCity)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBadge(Icons.Outlined.Business)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = company.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (!company.legalName.isNullOrBlank() && company.legalName != company.name) {
                Text(
                    text = company.legalName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!company.taxId.isNullOrBlank()) {
                Text(
                    text = "CUIT ${formatCuit(company.taxId)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Mismos textos que la web para el tipo de empresa
private fun companyType(type: String?): String? = when (type) {
    "organization" -> "Organización"
    "individual" -> "Autónomo / individual"
    else -> null
}

// "30712345671" se muestra como "30-71234567-1"
private fun formatCuit(value: String): String =
    if (value.length == 11) "${value.take(2)}-${value.substring(2, 10)}-${value.last()}" else value