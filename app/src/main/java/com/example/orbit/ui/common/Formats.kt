package com.example.orbit.ui.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val amountFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.forLanguageTag("es-AR")))
private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

// Importe con formato argentino: "1210.00" se muestra como "1.210,00"
fun formatAmount(value: String): String = amountFormat.format(value.toBigDecimal())

// Fecha del backend: "2026-11-29" se muestra como "29/11/2026"
fun formatDate(value: String): String = LocalDate.parse(value).format(dateFormatter)

// Tamaño de archivo en B, KB o MB según cuántos bytes tenga
fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
        bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}