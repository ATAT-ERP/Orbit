package com.example.orbit.ui.accounting

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.AccountDto
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.stateMessageItem

// Sangría por nivel; las líneas de estructura se dibujan en el centro de cada escalón
private val LevelIndent = 16.dp
private val RowStart = 12.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChartOfAccountsScreen(viewModel: ChartOfAccountsViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::updateQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            enabled = uiState.result is ChartOfAccountsResult.Content,
            placeholder = { Text("Buscar por código o nombre") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (uiState.query.isNotEmpty()) {
                {
                    IconButton(onClick = { viewModel.updateQuery("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Limpiar búsqueda")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)
        ) {
            when (val result = uiState.result) {
                is ChartOfAccountsResult.Loading -> stateMessageItem("Cargando plan de cuentas...", showProgress = true)
                is ChartOfAccountsResult.Empty -> stateMessageItem("Esta compañía todavía no tiene cuentas contables.")
                is ChartOfAccountsResult.Error -> errorItem(result.message, viewModel::retry)
                is ChartOfAccountsResult.Content -> {
                    val rows = uiState.rows
                    val shown = rows.count { it is ChartRow.Account }
                    item(key = "count") {
                        Text(
                            text = if (uiState.searching) "$shown de ${result.total} cuentas" else "${result.total} cuentas",
                            modifier = Modifier.padding(bottom = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rows.isEmpty()) {
                        stateMessageItem("No se encontraron cuentas con esa búsqueda.")
                    }
                    items(rows, key = ::rowKey) { row ->
                        when (row) {
                            is ChartRow.Classification -> {
                                ClassificationHeader(
                                    row = row,
                                    // Durante la búsqueda las clasificaciones quedan abiertas
                                    onClick = { if (!uiState.searching) viewModel.toggleClassification(row.type) },
                                    modifier = Modifier.animateItemPlacement()
                                )
                            }
                            is ChartRow.Account -> AccountRow(
                                row = row,
                                tone = classificationTone(row.node.account.accountType),
                                showPath = uiState.searching,
                                onToggle = { viewModel.toggleAccount(row.node.account.id) },
                                onOpen = { viewModel.openAccount(row) },
                                modifier = Modifier.animateItemPlacement()
                            )
                        }
                    }
                }
            }
        }
    }

    uiState.selected?.let { row ->
        AccountDetailSheet(row = row, onDismiss = viewModel::closeAccount)
    }
}

private fun rowKey(row: ChartRow): String = when (row) {
    is ChartRow.Classification -> "type_${row.type}"
    is ChartRow.Account -> "account_${row.node.account.id}"
}

// Color propio de cada clasificación, los mismos tonos de PortalWeb. Solo identifica la clasificación.
private fun classificationTone(type: String): Color = when (type) {
    "ASSET" -> Color(0xFF4A6FA5)
    "LIABILITY" -> Color(0xFFB07A2A)
    "EQUITY" -> Color(0xFF7D5BA6)
    "REVENUE" -> Color(0xFF4F7A6B)
    "EXPENSE" -> Color(0xFFCA6771)
    else -> Color(0xFF3B4F5E)
}

// Encabezado de una clasificación: franja y fondo de su color, nombre, cantidad y flecha
@Composable
private fun ClassificationHeader(row: ChartRow.Classification, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tone = classificationTone(row.type)
    val rotation by animateFloatAsState(if (row.expanded) 180f else 0f, label = "Flecha")

    Row(
        modifier = modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tone.copy(alpha = 0.10f))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(56.dp)
                .background(tone)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = AccountingLabels.accountType(row.type),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tone
            )
            Text(
                text = "${row.count} ${if (row.count == 1) "cuenta" else "cuentas"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Outlined.ExpandMore,
            contentDescription = if (row.expanded) "Cerrar clasificación" else "Abrir clasificación",
            modifier = Modifier
                .padding(end = 12.dp)
                .rotate(rotation),
            tint = tone
        )
    }
}

// Fila compacta de una cuenta. Las agrupaciones (cuentas con subcuentas) se abren y cierran
// y muestran su detalle con el botón de información; las demás abren el detalle al tocarlas.
@Composable
private fun AccountRow(
    row: ChartRow.Account,
    tone: Color,
    showPath: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val account = row.node.account
    val isGroup = row.node.children.isNotEmpty() && !showPath
    val lineColor = MaterialTheme.colorScheme.outline
    val rotation by animateFloatAsState(if (row.expanded) 180f else 0f, label = "Flecha")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isGroup) tone.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface)
                .clickable(onClick = if (isGroup) onToggle else onOpen)
                // Una línea vertical por cada nivel superior y un tramo hacia la cuenta
                .drawBehind {
                    val step = LevelIndent.toPx()
                    val start = RowStart.toPx()
                    val stroke = 1.dp.toPx()
                    for (level in 0 until row.depth) {
                        val x = start + level * step + step / 2
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), stroke)
                    }
                    if (row.depth > 0) {
                        val x = start + (row.depth - 1) * step + step / 2
                        drawLine(lineColor, Offset(x, size.height / 2), Offset(x + step / 2, size.height / 2), stroke)
                    }
                }
                .padding(start = RowStart + LevelIndent * row.depth, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            ) {
                if (showPath && row.parents.isNotEmpty()) {
                    Text(
                        text = row.parents.joinToString(" › ") { it.name },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isGroup) FontWeight.SemiBold else FontWeight.Normal
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = account.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isGroup) {
                        val count = row.node.children.size
                        Text(
                            text = "$count ${if (count == 1) "subcuenta" else "subcuentas"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!account.isActive) {
                        Text(
                            text = "Inactiva",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (isGroup) {
                IconButton(onClick = onOpen) {
                    Icon(Icons.Outlined.Info, contentDescription = "Ver detalle de ${account.name}", tint = tone)
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (row.expanded) "Cerrar agrupación" else "Abrir agrupación",
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .rotate(rotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    }
}

// Detalle de la cuenta en una hoja inferior; al cerrarla la lista queda como estaba
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDetailSheet(row: ChartRow.Account, onDismiss: () -> Unit) {
    val account = row.node.account
    val tone = classificationTone(account.accountType)
    val classification = AccountingLabels.accountType(account.accountType)
    val parent: AccountDto? = row.parents.lastOrNull()
    val subaccounts = row.node.children.size

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 44.dp)
                        .background(tone, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = account.code,
                        style = MaterialTheme.typography.titleSmall,
                        color = tone
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            FieldRows(
                "Clasificación" to classification,
                "Cuenta superior" to (parent?.let { "${it.code} · ${it.name}" } ?: "Ninguna"),
                "Ubicación" to (listOf(classification) + row.parents.map { it.name }).joinToString(" › "),
                "Nivel" to (row.parents.size + 1).toString(),
                "Subcuentas" to subaccounts.toString(),
                "Estado" to if (account.isActive) "Activa" else "Inactiva"
            )
        }
    }
}