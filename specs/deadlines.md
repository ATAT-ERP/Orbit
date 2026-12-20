# Vencimientos (Deadlines)

## Objetivo y alcance

Consultar desde Orbit los vencimientos y tareas de la empresa activa registrados en el módulo Deadlines de NexusBack, con su estado, filtros y el detalle de cada uno (#33). Desde el detalle se puede completar una tarea pendiente (#34). No incluye crear, editar, eliminar ni reabrir vencimientos.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Vencimientos" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta los vencimientos de la empresa activa. Mientras espera muestra un estado de carga.
3. Arriba se ven cuatro contadores: Pendientes, Próximas, Vencidas y Completadas. Debajo, los vencimientos agrupados por día en orden cronológico; cada día muestra su fecha completa y la cantidad de tareas.
4. Cada vencimiento muestra su nombre, el período si lo tiene y su estado.
5. El panel "Filtros" se abre y se cierra al tocarlo. Buscar consulta con el estado y las fechas cargados; Limpiar filtros los borra y vuelve a consultar.
6. Al tocar un vencimiento se abre su detalle. El botón Atrás vuelve a la lista.
7. Si la tarea está pendiente, el detalle muestra "Completar vencimiento". Después de confirmar, la tarea pasa a "Completada", aparece el aviso "Tarea completada." y, al volver, la lista ya está actualizada.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad toma de la pantalla "Vencimientos" de PortalWeb (`src/pages/deadlines/DeadlinesPage.vue`) los estados, sus textos y colores, los indicadores, los filtros y los mensajes, adaptados a Android. En lugar del calendario mensual y el panel del día, como pide el issue, se usa una lista cronológica agrupada por día. El título está en la barra superior.
- Estados, con el mismo orden de prioridad que la web: "Vencida" si NexusBack la marca como vencida, "Próxima a vencer" si vence dentro de siete días, y si no, "Completada" o "Pendiente" según su estado guardado. Cada estado tiene el color de la web: azul pendiente, amarillo próxima, rojo vencida y verde completada.
- Sin filtro de fechas se muestran todos los vencimientos de la empresa, sin limitarse a un mes, porque no hay calendario.
- Cliente: en NexusBack el cliente de un vencimiento es la compañía. Orbit muestra siempre los de la empresa activa, como el resto de la app, y no ofrece el selector de cliente de la web; para ver otro cliente se cambia la empresa activa.
- Filtro de estado con los cuatro estados que se muestran (Pendientes, Próximas, Vencidas y Completadas). NexusBack solo filtra pendiente o completada, así que Orbit pide la lista completa del rango y separa el estado sobre ella. Desde y Hasta usan la fecha de vencimiento y los filtra NexusBack.
- Los contadores resumen lo consultado con el rango de fechas aplicado, sin descontar el filtro de estado.
- Vacío: sin filtros, "No hay vencimientos en esta compañía."; con filtros, "No hay tareas que coincidan con los filtros.".
- Errores de la lista, con reintento: rango invertido (400), "La fecha final debe ser igual o posterior a la inicial."; otro error, "No se pudieron cargar los vencimientos. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- La lista observa la empresa activa: al cambiarla se borran los filtros y se vuelve a consultar.
- El botón "Actualizar" vuelve a consultar conservando los filtros; permanece deshabilitado durante la carga.
- El detalle se consulta al abrirlo y muestra nombre, estado, vencimiento, período ("—" si no tiene), compañía, fecha de registro y de última modificación, y las observaciones ("Sin observaciones." si no tiene). Errores, con reintento: 404, "No se encontró la tarea o ya no tenés acceso a ella."; otro error, "No se pudo cargar el vencimiento. Intentá nuevamente."; fallo de conexión, mensaje común.
- Diferencias con la web: lista en lugar de calendario; sin selector de cliente; filtro con cuatro estados en lugar de dos; detalle en una pantalla en lugar del diálogo de edición; sin crear, editar, completar ni eliminar.
- Además de los `GET`, se usa un único `PATCH` para completar.

## Completar un vencimiento (#34)

- El botón "Completar vencimiento" aparece al final del detalle solo si el estado guardado es pendiente, también cuando la tarea está vencida o próxima a vencer. Una tarea completada no lo muestra.
- Antes de enviar se pide confirmación: "¿Querés marcar "nombre" como completada?" con Cancelar y Completar. Cancelar no cambia nada.
- Mientras se guarda, el botón muestra "Completando..." con un indicador y no se puede volver a tocar; el ViewModel tampoco envía un segundo pedido.
- El estado no se cambia en la app hasta que NexusBack responde bien. Con la respuesta, el detalle muestra la tarea actualizada (estado y colores calculados por el backend) y el aviso "Tarea completada.", el texto de la web.
- La lista se entera por la misma marca que usa Archivos después de una carga: al volver, se consulta de nuevo con los filtros que tenía, y se actualizan los contadores.
- Errores, con los textos de la web y sin cambiar la tarea mostrada: 403, "No tenés permiso para modificar esta tarea o su compañía está inactiva."; 404, "No se encontró la tarea o ya no tenés acceso a ella."; otro error, "No se pudo actualizar el estado de la tarea."; fallo de conexión, mensaje común. El error aparece sobre el botón y se puede volver a intentar.
- Diferencias con la web: se completa desde el detalle en lugar del panel del día y se pide confirmación, como indica el issue; la web completa directamente. No se ofrece reabrir.

## Recordatorios

Avisos en el celular de los vencimientos pendientes, pedidos por el equipo junto con el issue #37. Solo existen en Orbit: NexusBack no cambia.

- En Vencimientos, el engranaje de la barra superior abre "Recordatorios": un interruptor "Avisarme de los vencimientos" y el horario (24 h, por defecto 09:00). Guardar aplica el cambio; Cancelar lo descarta.
- A ese horario, una vez por día, Orbit consulta los vencimientos de todas las empresas del usuario y avisa de cada tarea pendiente que vence en 3 días ("Vence en 3 días: IVA" / "Distribuidora Andina · vence el 22/12/2026") o hoy ("Vence hoy: IVA" / empresa y período). Las tareas vencidas se juntan en un solo aviso diario: con una, "Tarea vencida: Ganancias" / empresa y fecha; con varias, "Tenés 3 tareas vencidas" / "Revisalas en Vencimientos.". Tocar un aviso abre la app.
- Cada día se vuelve a consultar NexusBack, así una tarea completada deja de avisar.
- Desde Android 13, al activar los avisos se pide el permiso de notificaciones. Si se rechaza, el diálogo muestra "Para recibir avisos, permití las notificaciones de Orbit en los ajustes del teléfono." y no se activan.
- El horario se guarda solo en el teléfono. Al cerrar sesión los recordatorios se apagan; sin sesión no se avisa.
- Android puede demorar el aviso unos minutos para ahorrar batería, y espera a tener conexión para consultar.
- Código: `reminders/` (lógica de los avisos, horario guardado, revisión diaria con WorkManager y notificaciones) y `ui/deadlines/ReminderSettingsDialog.kt`.

## Dependencias

Contrato consumido: [`docs/nexusback/deadlines.md`](../docs/nexusback/deadlines.md).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).
Componentes compartidos: filtros y estados de lista de `ui/common`; el estado y su etiqueta en `ui/deadlines/DeadlineState.kt`.

## Criterios de aceptación

- Se accede al módulo desde el menú de navegación.
- Se visualizan los vencimientos de la empresa seleccionada, en orden cronológico y agrupados por día.
- Los cuatro estados se diferencian visualmente.
- Los filtros por estado y fechas funcionan y se pueden limpiar.
- Se puede consultar el detalle de un vencimiento.
- Se manejan la carga, los errores y la ausencia de resultados.
- Al cambiar de empresa se actualiza la información.
- Se puede completar una tarea pendiente con confirmación previa, sin envíos duplicados; el detalle y la lista reflejan el cambio y los errores no alteran la información mostrada (#34).

## Verificaciones realizadas

- Tests unitarios: `DeadlinesViewModelTest` (consulta de la empresa activa y agrupación por día, contadores por estado, filtro de estado, envío de fechas, vacío con y sin filtros, limpiar filtros, rango invertido, fallo de conexión y cambio de empresa) y `DeadlineDetailViewModelTest` (detalle con la empresa activa, 404 y reintento tras un fallo de conexión).
- Tests de completar (#34): `DeadlineDetailViewModelTest` (envío del estado y aviso, tarea ya completada sin envío, sin envíos duplicados mientras se guarda, rechazo 403 sin cambios y reintento tras un fallo de conexión) y `DeadlinesViewModelTest` (recarga con los mismos filtros).
- Emulador (#34), con los datos de prueba: sin botón en una tarea completada, Cancelar sin cambios, completar una tarea vencida filtrada (aviso "Tarea completada.", estado y colores actualizados), y la lista al volver con el mismo filtro y los contadores actualizados.
- El proyecto compila y pasan todos los tests unitarios (56).
- Datos de prueba cargados en NexusBack local para el usuario de prueba: seis vencimientos con los cuatro estados en "Distribuidora Andina S.A." y uno en "Kiosco La Viyuya".
- Emulador, con esos datos: contadores, lista agrupada por día con los colores de cada estado, detalle con y sin período, filtro por estado y por rango de fechas, Limpiar filtros, cambio de empresa (una tarea en "Kiosco La Viyuya" y vacío en "Estudio Ríos y Asociados") y acceso desde el inicio.

## Excluidos

- Crear, editar, eliminar y reabrir vencimientos.
- Reabrir vencimientos completados.
- Resumen de vencimientos en Home (#35).
- Calendario mensual y selector de cliente de la web.
- Recordatorios con hora exacta (necesitaría el permiso de alarmas exactas) y abrir el detalle de la tarea desde el aviso.
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.
