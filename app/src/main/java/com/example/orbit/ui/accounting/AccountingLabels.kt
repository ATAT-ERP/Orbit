package com.example.orbit.ui.accounting

// Textos de los códigos contables, iguales a los de PortalWeb (src/constants/accounting.constants.js)
object AccountingLabels {
    private val statuses = mapOf(
        "POSTED" to "Publicado",
        "REVERSED" to "Revertido"
    )

    private val sources = mapOf(
        "MANUAL" to "Manual",
        "INVOICE" to "Factura",
        "PAYMENT" to "Pago",
        "IMPORT" to "Importación"
    )

    fun status(value: String): String = statuses[value] ?: value

    fun source(value: String): String = sources[value] ?: value
}