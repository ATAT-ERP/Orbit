package com.example.orbit.reminders

import com.example.orbit.data.model.DeadlineDto
import com.example.orbit.ui.common.formatDate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Días antes del vencimiento en que llega el primer aviso
const val DAYS_BEFORE = 3L

// Id fijo del aviso de tareas vencidas, así cada día reemplaza al anterior
private const val OVERDUE_ID = 1

data class CompanyDeadline(val companyName: String, val deadline: DeadlineDto)

// Aviso listo para mostrar como notificación
data class Reminder(val id: Int, val title: String, val text: String)

// Avisos del día: tareas pendientes que vencen hoy o dentro de 3 días, y un resumen de las vencidas
fun buildReminders(items: List<CompanyDeadline>, today: LocalDate): List<Reminder> {
    val pending = items.filter { it.deadline.status == "pending" }
    val upcoming = pending.mapNotNull { item ->
        val deadline = item.deadline
        when (LocalDate.parse(deadline.dueDate)) {
            today -> Reminder(deadline.id.hashCode(), "Vence hoy: ${deadline.name}", detail(item))
            today.plusDays(DAYS_BEFORE) -> Reminder(
                deadline.id.hashCode(),
                "Vence en $DAYS_BEFORE días: ${deadline.name}",
                "${detail(item)} · vence el ${formatDate(deadline.dueDate)}"
            )
            else -> null
        }
    }
    val overdue = pending.filter { LocalDate.parse(it.deadline.dueDate).isBefore(today) }
    val overdueReminder = when (overdue.size) {
        0 -> null
        1 -> overdue.first().let { item ->
            Reminder(
                OVERDUE_ID,
                "Tarea vencida: ${item.deadline.name}",
                "${item.companyName} · venció el ${formatDate(item.deadline.dueDate)}"
            )
        }
        else -> Reminder(OVERDUE_ID, "Tenés ${overdue.size} tareas vencidas", "Revisalas en Vencimientos.")
    }
    return listOfNotNull(overdueReminder) + upcoming
}

// Empresa y, si tiene, el período de la tarea
private fun detail(item: CompanyDeadline): String =
    listOfNotNull(item.companyName, item.deadline.period).joinToString(" · ")

// Próxima vez que toca avisar: hoy a ese horario si todavía no pasó, si no mañana
fun nextRun(now: LocalDateTime, time: LocalTime): LocalDateTime {
    val today = now.toLocalDate().atTime(time)
    return if (today.isAfter(now)) today else today.plusDays(1)
}