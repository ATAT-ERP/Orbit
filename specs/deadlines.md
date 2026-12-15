# Vencimientos (Deadlines)

## Objetivo y alcance

Consultar desde Orbit los vencimientos y tareas de la empresa activa registrados en el módulo Deadlines de NexusBack, con su estado, filtros y el detalle de cada uno (#33). Es solo de consulta: no incluye crear, editar, eliminar ni completar vencimientos.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Vencimientos" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta los vencimientos de la empresa activa. Mientras espera muestra un estado de carga.
3. Arriba se ven cuatro contadores: Pendientes, Próximas, Vencidas y Completadas. Debajo, los vencimientos agrupados por día en orden cronológico; cada día muestra su fecha completa y la cantidad de tareas.
4. Cada vencimiento muestra su nombre, el período si lo tiene y su estado.
5. El panel "Filtros" se abre y se cierra al tocarlo. Buscar consulta con el estado y las fechas cargados; Limpiar filtros los borra y vuelve a consultar.
6. Al tocar un vencimiento se abre su detalle. El botón Atrás vuelve a la lista.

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
- El detalle se consulta al abrirlo y muestra nombre, estado, vencimiento, período ("—" si no tiene), compañía, fecha de registro y de última modificación, y las observaciones ("Sin observaciones." si no tiene). Errores, con reintento: 404, "No se encontró la tarea o ya no tenés acceso a ella."; otro error, "No se pudo cargar el vencimiento. Intentá nuevamente."; fallo de conexión, mensaje común.
- Diferencias con la web: lista en lugar de calendario; sin selector de cliente; filtro con cuatro estados en lugar de dos; detalle en una pantalla en lugar del diálogo de edición; sin crear, editar, completar ni eliminar.
- Solo se consumen endpoints `GET`.

## Dependencias

Contrato consumido: [`docs/nexusback/deadlines.md`](../docs/nexusback/deadlines.md).
Empresa activa: `dto/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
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

## Verificaciones realizadas

- Tests unitarios: `DeadlinesViewModelTest` (consulta de la empresa activa y agrupación por día, contadores por estado, filtro de estado, envío de fechas, vacío con y sin filtros, limpiar filtros, rango invertido, fallo de conexión y cambio de empresa) y `DeadlineDetailViewModelTest` (detalle con la empresa activa, 404 y reintento tras un fallo de conexión).
- El proyecto compila y pasan todos los tests unitarios (56).
- Datos de prueba cargados en NexusBack local para el usuario de prueba: seis vencimientos con los cuatro estados en "Distribuidora Andina S.A." y uno en "Kiosco La Viyuya".
- Pendiente: recorrer la sección en el emulador con esos datos.

## Excluidos

- Crear, editar, eliminar y reabrir vencimientos.
- Completar vencimientos (#34).
- Resumen de vencimientos en Home (#35).
- Calendario mensual y selector de cliente de la web.
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.