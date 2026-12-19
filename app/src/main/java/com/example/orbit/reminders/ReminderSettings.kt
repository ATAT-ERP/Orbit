package com.example.orbit.reminders

import android.content.Context
import java.time.LocalTime

// Configuración de los recordatorios; se guarda solo en este teléfono
data class ReminderConfig(val enabled: Boolean = false, val time: LocalTime = LocalTime.of(9, 0))

class ReminderSettings(context: Context) {
    private val prefs = context.getSharedPreferences("recordatorios", Context.MODE_PRIVATE)

    fun load(): ReminderConfig = ReminderConfig(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        time = LocalTime.of(prefs.getInt(KEY_HOUR, 9), prefs.getInt(KEY_MINUTE, 0))
    )

    fun save(config: ReminderConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putInt(KEY_HOUR, config.time.hour)
            .putInt(KEY_MINUTE, config.time.minute)
            .apply()
    }

    private companion object {
        const val KEY_ENABLED = "activados"
        const val KEY_HOUR = "hora"
        const val KEY_MINUTE = "minuto"
    }
}