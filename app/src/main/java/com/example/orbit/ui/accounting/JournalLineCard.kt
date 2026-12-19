package com.example.orbit.ui.accounting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.orbit.data.model.JournalLineDto
import com.example.orbit.ui.common.FieldRows
import com.example.orbit.ui.common.PanelCard
import com.example.orbit.ui.common.formatAmount

// Movimiento de un asiento: cuenta, concepto e importes en Debe y Haber.
// Se usa en el detalle del asiento y en el Libro Diario.
@Composable
fun JournalLineCard(line: JournalLineDto) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${line.accountCode} ${line.accountName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = line.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FieldRows(
                "Debe" to lineAmount(line.debit),
                "Haber" to lineAmount(line.credit)
            )
        }
    }
}

// El lado sin importe se muestra con un guion
private fun lineAmount(value: String): String {
    return if (value.toBigDecimal().signum() == 0) "—" else formatAmount(value)
}