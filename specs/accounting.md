# Asientos contables (Accounting)

## Objetivo y alcance

Consultar desde Orbit los asientos contables de la empresa activa registrados en el módulo Accounting de NexusBack, y el detalle de cada uno con sus movimientos. Es solo de consulta: no incluye crear, editar, publicar ni revertir asientos ni borradores. Las pestañas de estado y los filtros de la lista se agregaron en el issue #22.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Asientos contables" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta el historial de asientos de la empresa activa. Mientras espera muestra un estado de carga.
3. Cada asiento muestra número, fecha contable, descripción y estado.
4. Al tocar un asiento se abre su detalle. El botón Atrás vuelve a la lista.
5. Las pestañas Todos, Publicados y Revertidos cambian el estado consultado. El panel "Filtros" se abre y se cierra al tocarlo; Buscar consulta con el origen y las fechas cargados y Limpiar filtros los borra.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad imita la pantalla "Asientos contables" de PortalWeb (`src/pages/accounting/JournalEntriesPage.vue`), adaptada a Android: mismos datos, textos, etiquetas y mensajes de error. Las tarjetas de la web se presentan como lista de tarjetas y el diálogo de detalle como pantalla. El título está en la barra superior.
- La lista muestra solo el historial contable (asientos publicados y revertidos), como el dashboard. Los borradores, que la web muestra en otra pestaña y consulta con otro endpoint, quedan fuera.
- Orden: del más reciente al más antiguo, como en PortalWeb. NexusBack entrega el historial en orden contable ascendente (fecha y número) y Orbit lo invierte.
- Estados con los textos de PortalWeb (`src/constants/accounting.constants.js`): "Publicado" y "Revertido". Orígenes: "Manual", "Factura", "Pago" e "Importación". Fechas como `dd/MM/aaaa`.
- Estados de la lista: carga, contenido (con la cantidad: "1 resultado", "N resultados"), vacío y error con reintento. Vacío, con los textos de la web: con filtros, "No se encontraron asientos con esos filtros."; sin filtros, según la pestaña, "No hay asientos publicados en esta compañía.", "No hay asientos revertidos en esta compañía." o "Todavía no hay asientos en esta compañía.". La lista observa la empresa activa y vuelve a consultar al cambiarla, pasando antes por el estado de carga.
- Errores de la lista, como en PortalWeb: 400 (fecha inválida), "Revisá las fechas ingresadas e intentá nuevamente."; 403, "No tenés permiso para consultar los asientos de esta compañía."; otro error, "No se pudieron cargar los asientos. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- El detalle se consulta al abrirlo y muestra número, estado, descripción, fecha contable, origen (con el identificador de origen si existe), moneda y fecha de registro, y luego los movimientos: cuenta (código y nombre), concepto, Debe y Haber. Como en la web, el lado sin importe se muestra con un guion y, si no hay movimientos, "Este asiento no tiene movimientos.".
- Total Debe y Total Haber se muestran al final del detalle, como en la web. Son la suma de los movimientos solo para mostrarla: Orbit no valida el balance ni hace cálculos contables.
- Los importes se muestran con formato argentino (`1.210,00`), como en PortalWeb, a partir del texto decimal que devuelve NexusBack (`ui/common/Formats.kt`).
- Errores del detalle, con reintento: 403, falta de permiso; 404, "El asiento ya no está disponible. Actualizá el listado."; otro error, "No se pudo cargar el detalle. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- Solo se consumen endpoints `GET`.

## Filtros (#22)

- Como en PortalWeb: pestañas de estado debajo del título y, en un panel plegable que indica cuántos filtros hay cargados, Origen (Manual, Factura, Pago, Importación), Desde y Hasta (fecha contable), con Buscar y Limpiar filtros. Filtros y resultados se desplazan juntos.
- NexusBack filtra: Orbit envía `status`, `source_type`, `accounting_date_from` y `accounting_date_to`, solo los que tienen valor. No hay filtros locales.
- Cambiar de pestaña consulta enseguida con los filtros cargados. Limpiar filtros los borra y vuelve a consultar, conservando la pestaña. Al cambiar de empresa vuelve a Todos y sin filtros.
- Diferencias con la web: no hay pestaña Borradores, porque la lista muestra solo el historial; la web filtra la pestaña en el navegador y Orbit pide el estado al backend.

## Dependencias

Contrato consumido: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).
Componentes de filtros compartidos: `ui/common/FilterFields.kt` y `ui/common/ListStates.kt`.

## Criterios de aceptación

- Se visualizan los asientos de la empresa activa.
- Se puede consultar el detalle de cada asiento.
- Los movimientos muestran correctamente cuentas e importes.
- Se respetan los estados devueltos por el backend.
- No se incorporan operaciones de modificación contable.
- Las pestañas y los filtros se aplican, se pueden limpiar y, sin coincidencias, se muestra el estado vacío (#22).

## Verificaciones realizadas

- Endpoints probados contra NexusBack local con el usuario de prueba: las tres empresas devuelven un historial de asientos vacío, sin errores de permiso ni de conexión.
- El proyecto compila.
- Emulador (#22): pestañas con sus mensajes de vacío, filtro por origen sin coincidencias, calendario de Desde y Hasta y Limpiar filtros conservando la pestaña.
- Tests unitarios de los filtros (#22): `JournalEntriesViewModelTest` (consulta inicial y orden, envío de origen y fechas, pestaña con filtros, vacío con y sin filtros, limpiar conservando la pestaña, fecha rechazada y cambio de empresa).
- Pendiente: no se probó en el emulador la sección ni la lista con asientos, ni el detalle, porque las empresas de prueba no tienen asientos. El contrato del detalle se verificó leyendo el código del backend y se probará cuando haya datos.

## Excluidos

- Borradores y la pestaña "Borradores" de PortalWeb.
- Creación, edición, publicación y reversión de asientos.
- Referencia "Revierte el asiento" / "Revertido por el asiento" que muestra la web en cada tarjeta: no forma parte del issue.
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.