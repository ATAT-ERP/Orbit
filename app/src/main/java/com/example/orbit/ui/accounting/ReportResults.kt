package com.example.orbit.ui.accounting

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.GeneralLedgerRowDto
import com.example.orbit.data.model.TrialBalanceRowDto
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.SectionTitle
import com.example.orbit.ui.common.formatAmount
import com.example.orbit.ui.common.formatDate

// Resultados de cada reporte, armados como items de la lista de la pantalla de reportes

fun LazyListScope.dailyJournalItems(entries: List<DailyJournalEntry>) {
    resultHeader("Asientos contables", entries.size, "asiento", "asientos")
    if (entries.isEmpty()) {
        emptyResult("No hay asientos para el período seleccionado.")
        return
    }
    items(entries, key = { it.entry.id }) { entry ->
        DailyJournalCard(entry)
    }
}

fun LazyListScope.generalLedgerItems(result: ReportResult.GeneralLedger) {
    item(key = "ledger_summary") {
        LedgerSummary(result)
    }
    resultHeader("Movimientos de la cuenta", result.rows.size, "movimiento", "movimientos")
    if (result.rows.isEmpty()) {
        emptyResult("La cuenta no tiene movimientos en el período seleccionado.")
        return
    }
    // Un asiento puede mover la misma cuenta en varias líneas, por eso no se usa el número como clave
    items(result.rows) { row ->
        LedgerRowCard(row)
    }
}

fun LazyListScope.trialBalanceItems(rows: List<TrialBalanceRowDto>) {
    resultHeader("Saldos por cuenta", rows.size, "cuenta", "cuentas")
    if (rows.isEmpty()) {
        emptyResult("No hay cuentas con movimientos en el período seleccionado.")
        return
    }
    items(rows, key = { it.account }) { row ->
        TrialBalanceCard(row)
    }
}

// Título del resultado con la cantidad a la derecha, por ejemplo "3 asientos"
private fun LazyListScope.resultHeader(title: String, count: Int, singular: String, plural: String) {
    item(key = "result_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(title, modifier = Modifier.weight(1f))
            Text(
                text = "$count ${if (count == 1) singular else plural}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun LazyListScope.emptyResult(message: String) {
    item(key = "result_empty") {
        Text(
            text = message,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Asiento del Libro Diario: al tocarlo se despliegan sus movimientos y los totales
@Composable
private fun DailyJournalCard(item: DailyJournalEntry) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val entry = item.entry

    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Asiento N.º ${entry.number}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatDate(entry.accountingDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${entry.lines.size} ${if (entry.lines.size == 1) "movimiento" else "movimientos"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Ocultar movimientos" else "Ver movimientos",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.lines.forEach { line ->
                        JournalLineCard(line)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    FieldRows(
                        "Total Debe" to formatAmount(item.totalDebit),
                        "Total Haber" to formatAmount(item.totalCredit)
                    )
                }
            }
        }
    }
}

// Resumen del Libro Mayor: cuenta consultada, totales del período y saldo al último movimiento
@Composable
private fun LedgerSummary(result: ReportResult.GeneralLedger) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Cuenta ${result.account.code}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = result.account.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val lastRow = result.rows.lastOrNull()
            if (lastRow != null) {
                FieldRows(
                    "Debe del período" to formatAmount(result.totalDebit),
                    "Haber del período" to formatAmount(result.totalCredit),
                    "Saldo acumulado al ${formatDate(lastRow.accountingDate)}" to formatAmount(lastRow.balance)
                )
            }
        }
    }
}

// Movimiento del Libro Mayor con el saldo que informa NexusBack después de aplicarlo
@Composable
private fun LedgerRowCard(row: GeneralLedgerRowDto) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = "Asiento N.º ${row.entryNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatDate(row.accountingDate),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = row.description,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            FieldRows(
                "Debe" to formatAmount(row.debit),
                "Haber" to formatAmount(row.credit),
                "Saldo" to formatAmount(row.balance)
            )
        }
    }
}

// Cuenta de Sumas y Saldos: totales de Debe y Haber y el saldo resultante
@Composable
private fun TrialBalanceCard(row: TrialBalanceRowDto) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = row.code,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FieldRows(
                "Debe" to formatAmount(row.totalDebit),
                "Haber" to formatAmount(row.totalCredit),
                "Saldo" to formatAmount(row.balance)
            )
        }
    }
}