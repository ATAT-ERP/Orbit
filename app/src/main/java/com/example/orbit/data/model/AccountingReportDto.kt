package com.example.orbit.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Movimiento del Libro Mayor con el saldo acumulado que calcula NexusBack
@Serializable
data class GeneralLedgerRowDto(
    @SerialName("accounting_date") val accountingDate: String,
    @SerialName("entry_number") val entryNumber: Int,
    val description: String,
    val debit: String,
    val credit: String,
    val balance: String
)

// Fila del balance de Sumas y Saldos: totales y saldo de una cuenta en el período
@Serializable
data class TrialBalanceRowDto(
    val account: Int,
    val code: String,
    val name: String,
    @SerialName("total_debit") val totalDebit: String,
    @SerialName("total_credit") val totalCredit: String,
    val balance: String
)