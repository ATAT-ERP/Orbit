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