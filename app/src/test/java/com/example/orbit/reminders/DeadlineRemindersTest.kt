package com.example.orbit.reminders

import com.example.orbit.data.model.DeadlineDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DeadlineRemindersTest {

    private val hoy = LocalDate.of(2026, 12, 19)

    private fun tarea(
        id: String,
        nombre: String,
        vence: LocalDate,
        estado: String = "pending",
        periodo: String? = null
    ) = DeadlineDto(
        id = id,
        company = "empresa",
        name = nombre,
        period = periodo,
        dueDate = vence.toString(),
        status = estado,
        notes = null,
        createdAt = "2026-12-01T10:00:00Z",
        updatedAt = "2026-12-01T10:00:00Z",
        overdue = vence.isBefore(hoy),
        dueSoon = false
    )

    private fun de(empresa: String, vararg tareas: DeadlineDto) = tareas.map { CompanyDeadline(empresa, it) }

    @Test
    fun `avisa el dia del vencimiento con la empresa y el periodo`() {
        val iva = tarea("a", "IVA", hoy, periodo = "11/2026")

        val avisos = buildReminders(de("Kiosco La Viyuya", iva), hoy)

        assertEquals(listOf(Reminder("a".hashCode(), "Vence hoy: IVA", "Kiosco La Viyuya · 11/2026")), avisos)
    }

    @Test
    fun `avisa tres dias antes con la fecha del vencimiento`() {
        val sueldos = tarea("b", "Sueldos", hoy.plusDays(3))

        val avisos = buildReminders(de("Distribuidora Andina", sueldos), hoy)

        assertEquals(
            listOf(Reminder("b".hashCode(), "Vence en 3 días: Sueldos", "Distribuidora Andina · vence el 22/12/2026")),
            avisos
        )
    }

    @Test
    fun `no avisa de otros dias ni de tareas completadas`() {
        val avisos = buildReminders(
            de(
                "Empresa",
                tarea("c", "En dos días", hoy.plusDays(2)),
                tarea("d", "En una semana", hoy.plusDays(7)),
                tarea("e", "Completada hoy", hoy, estado = "completed"),
                tarea("f", "Completada vencida", hoy.minusDays(4), estado = "completed")
            ),
            hoy
        )

        assertTrue(avisos.isEmpty())
    }

    @Test
    fun `una sola tarea vencida se nombra`() {
        val avisos = buildReminders(de("Estudio Ríos", tarea("g", "Ganancias", hoy.minusDays(2))), hoy)

        assertEquals(listOf(Reminder(1, "Tarea vencida: Ganancias", "Estudio Ríos · venció el 17/12/2026")), avisos)
    }

    @Test
    fun `varias vencidas de distintas empresas se juntan en un aviso que va primero`() {
        val items = de("Empresa A", tarea("h", "IIBB", hoy.minusDays(1)), tarea("i", "IVA", hoy)) +
            de("Empresa B", tarea("j", "Monotributo", hoy.minusDays(10)))

        val avisos = buildReminders(items, hoy)

        assertEquals(
            listOf(
                Reminder(1, "Tenés 2 tareas vencidas", "Revisalas en Vencimientos."),
                Reminder("i".hashCode(), "Vence hoy: IVA", "Empresa A")
            ),
            avisos
        )
    }

    @Test
    fun `la proxima revision es hoy si el horario no paso y si no manana`() {
        val nueve = LocalTime.of(9, 0)

        assertEquals(LocalDateTime.of(2026, 12, 19, 9, 0), nextRun(LocalDateTime.of(2026, 12, 19, 8, 30), nueve))
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 0), nextRun(LocalDateTime.of(2026, 12, 19, 9, 0), nueve))
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 0), nextRun(LocalDateTime.of(2026, 12, 19, 22, 15), nueve))
    }
}