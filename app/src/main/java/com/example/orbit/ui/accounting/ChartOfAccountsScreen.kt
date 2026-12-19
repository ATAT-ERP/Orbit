package com.example.orbit.ui.accounting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.AccountDto
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.IconBadge
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.errorItem
import com.example.orbit.ui.common.stateMessageItem

@Composable
fun ChartOfAccountsScreen(viewModel: ChartOfAccountsViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Consultá las cuentas contables de la compañía activa.",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::updateQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            enabled = uiState.result is ChartOfAccountsResult.Content,
            placeholder = { Text("Código o nombre") },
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
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (val result = uiState.result) {
                is ChartOfAccountsResult.Loading -> stateMessageItem("Cargando plan de cuentas...", showProgress = true)
                is ChartOfAccountsResult.Empty -> stateMessageItem("Esta compañía todavía no tiene cuentas contables.")
                is ChartOfAccountsResult.Error -> errorItem(result.message, viewModel::retry)
                is ChartOfAccountsResult.Content -> {
                    val groups = uiState.visibleGroups
                    val shown = groups.sumOf { it.accounts.size }
                    item(key = "count") {
                        Text(
                            text = if (uiState.searching) "$shown de ${result.total} cuentas" else "${result.total} cuentas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (groups.isEmpty()) {
                        stateMessageItem("No se encontraron cuentas con esa búsqueda.")
                    }
                    groups.forEach { group ->
                        val expanded = uiState.isExpanded(group.type)
                        item(key = "group_${group.type}") {
                            GroupHeader(
                                group = group,
                                expanded = expanded,
                                // Durante la búsqueda los grupos quedan abiertos
                                onClick = { if (!uiState.searching) viewModel.toggleGroup(group.type) }
                            )
                        }
                        if (expanded) {
                            items(group.accounts, key = { it.id }) { account ->
                                AccountRow(account) { viewModel.openAccount(account) }
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.selectedAccount?.let { account ->
        AccountDetailSheet(account = account, onDismiss = viewModel::closeAccount)
    }
}

// Encabezado de un tipo de cuenta: nombre, cantidad y flecha para abrir o cerrar
@Composable
private fun GroupHeader(group: AccountGroup, expanded: Boolean, onClick: () -> Unit) {
    val count = group.accounts.size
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
            IconBadge(Icons.Outlined.AccountTree)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AccountingLabels.accountType(group.type),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$count ${if (count == 1) "cuenta" else "cuentas"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Cerrar grupo" else "Abrir grupo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Cuenta dentro de su grupo: código, nombre y si está inactiva
@Composable
private fun AccountRow(account: AccountDto, onClick: () -> Unit) {
    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Código: ${account.code}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!account.isActive) {
                Text(
                    text = "Inactiva",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Detalle de la cuenta en una hoja inferior
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDetailSheet(account: AccountDto, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = account.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FieldRows(
                "Código" to account.code,
                "Tipo de cuenta" to AccountingLabels.accountType(account.accountType),
                "Estado" to if (account.isActive) "Activa" else "Inactiva"
            )
        }
    }
}