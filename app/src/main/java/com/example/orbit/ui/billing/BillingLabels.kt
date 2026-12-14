package com.example.orbit.ui.billing

object BillingLabels {

    private val statuses = mapOf(
        "draft" to "Borrador",
        "issued" to "Emitida",
        "cancelled" to "Cancelada"
    )

    private val invoiceTypes = mapOf(
        1 to "Factura A",
        6 to "Factura B",
        11 to "Factura C"
    )

    private val creditNoteTypes = mapOf(
        3 to "Nota de crédito A",
        8 to "Nota de crédito B",
        13 to "Nota de crédito C"
    )

    // Opciones de los filtros de Comprobantes
    val statusValues: List<String> = statuses.keys.toList()
    val invoiceTypeValues: List<Int> = invoiceTypes.keys.toList()
    val creditNoteTypeValues: List<Int> = creditNoteTypes.keys.toList()

    private val documentTypes = mapOf(
        80 to "CUIT",
        86 to "CUIL",
        87 to "CDI",
        96 to "DNI"
    )

    private val vatConditions = mapOf(
        1 to "IVA Responsable Inscripto",
        4 to "IVA Sujeto Exento",
        5 to "Consumidor Final",
        6 to "Responsable Monotributo",
        13 to "Monotributista Social",
        15 to "IVA No Alcanzado",
        16 to "Monotributo Trabajador Independiente Promovido"
    )

    private val vatRates = mapOf(
        3 to "0%",
        9 to "2,5%",
        8 to "5%",
        4 to "10,5%",
        5 to "21%",
        6 to "27%"
    )

    private val taxTreatments = mapOf(
        "taxed" to "Gravado",
        "exempt" to "Exento",
        "untaxed" to "No gravado",
        "not_discriminated" to "No discriminado"
    )

    fun status(value: String): String = statuses[value] ?: value

    fun creditNoteType(value: Int): String = creditNoteTypes[value] ?: value.toString()

    // Tipo de factura o de nota de crédito según su código fiscal
    fun voucherType(value: Int): String = invoiceTypes[value] ?: creditNoteType(value)

    fun documentType(value: Int): String = documentTypes[value] ?: value.toString()

    fun vatCondition(value: Int?): String =
        if (value == null) "—" else vatConditions[value] ?: value.toString()

    fun vatRate(value: Int?): String =
        if (value == null) "—" else vatRates[value] ?: value.toString()

    fun taxTreatment(value: String): String = taxTreatments[value] ?: value

    fun taxType(value: String): String = if (value == "vat") "IVA" else value

    fun date(value: String?): String {
        if (value == null) return "—"
        val (year, month, day) = value.split("-")
        return "$day/$month/$year"
    }
}