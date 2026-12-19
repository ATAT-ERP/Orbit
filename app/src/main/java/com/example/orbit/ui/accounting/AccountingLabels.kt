package com.example.orbit.ui.accounting

import com.example.orbit.data.model.AccountDto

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

    private val accountTypes = mapOf(
        "ASSET" to "Activo",
        "LIABILITY" to "Pasivo",
        "EQUITY" to "Patrimonio neto",
        "REVENUE" to "Ingresos",
        "EXPENSE" to "Gastos"
    )

    // Opciones del filtro de origen de los asientos
    val sourceValues: List<String> = sources.keys.toList()

    fun status(value: String): String = statuses[value] ?: value

    fun source(value: String): String = sources[value] ?: value

    // Tipos de cuenta en el orden en que se muestra el plan
    val accountTypeValues: List<String> = accountTypes.keys.toList()

    fun accountType(value: String): String = accountTypes[value] ?: value
}

// Orden por código con sus partes numéricas: 1.2 antes que 1.10
val accountCodeOrder = Comparator<AccountDto> { first, second ->
    val a = first.code.split(".")
    val b = second.code.split(".")
    a.zip(b).map { (x, y) ->
        val nx = x.toIntOrNull()
        val ny = y.toIntOrNull()
        if (nx != null && ny != null) nx.compareTo(ny) else x.compareTo(y)
    }.firstOrNull { it != 0 } ?: a.size.compareTo(b.size)
}