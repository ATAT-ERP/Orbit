package com.example.orbit.ui.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.orbit.dto.InvoiceDto

@Composable
fun InvoiceDetailScreen(viewModel: InvoiceDetailViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when (val state = uiState) {
                is InvoiceDetailUiState.Loading -> {
                    CircularProgressIndicator()
                }

                is InvoiceDetailUiState.Error -> {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { viewModel.retry() }) {
                            Text("Reintentar")
                        }
                    }
                }

                is InvoiceDetailUiState.InvoiceContent -> {
                    DetailList { invoiceContent(state.invoice) }
                }

                is InvoiceDetailUiState.CreditNoteContent -> {
                    DetailList { creditNoteContent(state) }
                }
            }
        }
    }
}

private fun LazyListScope.invoiceContent(invoice: InvoiceDto) {
    item {
        Text(text = "Detalle de factura", style = MaterialTheme.typography.headlineSmall)
    }
    item {
        SectionTitle("${invoice.invoiceTypeDisplay} · ${invoice.formattedNumber ?: "Sin número"}")
    }
    item {
        Fields(
            "Estado" to BillingLabels.status(invoice.status),
            "Punto de venta" to invoice.pointOfSaleNumber,
            "Fecha de emisión" to BillingLabels.date(invoice.issueDate),
            "Concepto" to invoice.conceptDisplay,
            "Servicio desde" to BillingLabels.date(invoice.serviceDateFrom),
            "Servicio hasta" to BillingLabels.date(invoice.serviceDateTo),
            "Vencimiento" to BillingLabels.date(invoice.dueDate)
        )
    }

    item { SectionTitle("Receptor") }
    item {
        Fields(
            "Nombre" to invoice.receiverName,
            "Documento" to "${BillingLabels.documentType(invoice.receiverDocumentType)} ${invoice.receiverDocumentNumber}",
            "Condición IVA" to BillingLabels.vatCondition(invoice.receiverVatCondition),
            "Domicilio" to invoice.receiverAddress
        )
    }

    item { SectionTitle("Emisor") }
    item {
        Fields(
            "Razón social" to (invoice.issuerLegalName ?: "—"),
            "CUIT" to (invoice.issuerTaxId ?: "—"),
            "Domicilio" to (invoice.issuerAddress ?: "—"),
            "Condición IVA" to BillingLabels.vatCondition(invoice.issuerVatCondition),
            "Ingresos brutos" to invoice.issuerGrossIncome.orEmpty().ifEmpty { "—" },
            "Inicio de actividad" to BillingLabels.date(invoice.issuerActivityStartDate)
        )
    }

    item { SectionTitle("Ítems") }
    if (invoice.items.isEmpty()) {
        item { Text("Sin ítems.") }
    } else {
        items(invoice.items, key = { "item-${it.id}" }) { item ->
            DetailCard(
                item.description,
                "Cantidad" to item.quantity,
                "Precio unitario" to item.unitPrice,
                "Descuento (%)" to item.discount,
                "Tratamiento" to BillingLabels.taxTreatment(item.taxTreatment),
                "IVA" to BillingLabels.vatRate(item.vatRate)
            )
        }
    }

    item { SectionTitle("Tributos") }
    if (invoice.taxes.isEmpty()) {
        item { Text("Sin tributos.") }
    } else {
        items(invoice.taxes, key = { "tax-${it.id}" }) { tax ->
            DetailCard(
                BillingLabels.taxType(tax.taxType),
                "Alícuota" to BillingLabels.vatRate(tax.vatRate),
                "Base" to tax.baseAmount,
                "Importe" to tax.amount
            )
        }
    }

    item { SectionTitle("Importes") }
    item {
        Fields(
            "Neto gravado" to invoice.netTaxed,
            "Neto no gravado" to invoice.netUntaxed,
            "Exento" to invoice.netExempt,
            "IVA" to invoice.vatAmount,
            "Total" to invoice.total
        )
    }
}

private fun LazyListScope.creditNoteContent(state: InvoiceDetailUiState.CreditNoteContent) {
    val creditNote = state.creditNote

    item {
        Text(text = "Detalle de nota de crédito", style = MaterialTheme.typography.headlineSmall)
    }
    item {
        SectionTitle("${BillingLabels.creditNoteType(creditNote.creditNoteType)} · ${creditNote.number ?: "Sin número"}")
    }
    item {
        Fields(
            "Estado" to BillingLabels.status(creditNote.status),
            "Punto de venta" to state.pointOfSaleNumber,
            "Fecha de emisión" to BillingLabels.date(creditNote.issueDate),
            "Receptor" to (creditNote.receiverName ?: "—"),
            "Documento" to (creditNote.receiverDocumentType?.let {
                "${BillingLabels.documentType(it)} ${creditNote.receiverDocumentNumber.orEmpty()}"
            } ?: "—"),
            "Condición IVA" to BillingLabels.vatCondition(creditNote.receiverVatCondition),
            "Domicilio receptor" to (creditNote.receiverAddress ?: "—"),
            "Emisor" to (creditNote.issuerLegalName ?: "—"),
            "CUIT emisor" to (creditNote.issuerTaxId ?: "—"),
            "Domicilio emisor" to (creditNote.issuerAddress ?: "—"),
            "Condición IVA emisor" to BillingLabels.vatCondition(creditNote.issuerVatCondition),
            "Ingresos brutos" to creditNote.issuerGrossIncome.orEmpty().ifEmpty { "—" },
            "Inicio de actividad" to BillingLabels.date(creditNote.issuerActivityStartDate)
        )
    }

    item { SectionTitle("Facturas asociadas") }
    if (creditNote.creditNoteInvoices.isEmpty()) {
        item { Text("Sin facturas asociadas.") }
    } else {
        items(creditNote.creditNoteInvoices, key = { "association-${it.id}" }) { association ->
            DetailCard(
                "ID de factura ${association.invoice}",
                "Total acreditado" to association.total
            )
        }
    }

    item { SectionTitle("Ítems") }
    if (state.items.isEmpty()) {
        item { Text("Sin ítems.") }
    } else {
        items(state.items, key = { "item-${it.id}" }) { item ->
            DetailCard(
                item.description,
                "ID de asociación" to item.creditNoteInvoice.toString(),
                "Cantidad" to item.quantity,
                "Precio unitario" to item.unitPrice,
                "Descuento (%)" to item.discount,
                "Tratamiento" to BillingLabels.taxTreatment(item.taxTreatment),
                "IVA" to BillingLabels.vatRate(item.vatRate)
            )
        }
    }

    item { SectionTitle("Importes") }
    item {
        Fields(
            "Neto gravado" to creditNote.netTaxed,
            "Neto no gravado" to creditNote.netUntaxed,
            "Exento" to creditNote.netExempt,
            "IVA" to creditNote.vatAmount,
            "Total" to creditNote.total
        )
    }
}

@Composable
private fun DetailList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun Fields(vararg fields: Pair<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        fields.forEach { (label, value) ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DetailCard(title: String, vararg fields: Pair<String, String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Fields(*fields)
        }
    }
}