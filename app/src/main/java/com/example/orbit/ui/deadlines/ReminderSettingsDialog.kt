package com.example.orbit.ui.deadlines

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.orbit.reminders.ReminderConfig
import com.example.orbit.reminders.ReminderNotifications
import com.example.orbit.reminders.ReminderScheduler
import com.example.orbit.reminders.ReminderSettings
import com.example.orbit.ui.common.ErrorMessage
import java.time.LocalTime

// Engranaje de Vencimientos: activar los avisos y elegir el horario en que llegan
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val settings = remember { ReminderSettings(context) }
    val saved = remember { settings.load() }
    var enabled by remember { mutableStateOf(saved.enabled) }
    var permissionDenied by remember { mutableStateOf(false) }
    val timeState = rememberTimePickerState(saved.time.hour, saved.time.minute, is24Hour = true)

    val save = {
        val config = ReminderConfig(enabled, LocalTime.of(timeState.hour, timeState.minute))
        settings.save(config)
        ReminderScheduler.schedule(context, config)
        onDismiss()
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else permissionDenied = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recordatorios") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Avisarme de los vencimientos", modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it; permissionDenied = false })
                }
                Text(
                    text = "Te avisamos 3 días antes y el día del vencimiento, a este horario. " +
                        "Si hay tareas vencidas, te lo recordamos cada día.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (enabled) {
                    TimeInput(state = timeState, modifier = Modifier.fillMaxWidth())
                }
                if (permissionDenied) {
                    ErrorMessage("Para recibir avisos, permití las notificaciones de Orbit en los ajustes del teléfono.")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val needsPermission = enabled && !ReminderNotifications.canNotify(context)
                when {
                    !needsPermission -> save()
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else -> permissionDenied = true
                }
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}