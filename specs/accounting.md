# Asientos contables (Accounting)

## Objetivo y alcance

Consultar desde Orbit los asientos contables de la empresa activa registrados en el módulo Accounting de NexusBack, y el detalle de cada uno con sus movimientos. Es solo de consulta: no incluye crear, editar, publicar ni revertir asientos, borradores, búsquedas ni filtros.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Asientos contables" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta el historial de asientos de la empresa activa. Mientras espera muestra un estado de carga.
3. Cada asiento muestra número, fecha contable, descripción y estado.
4. Al tocar un asiento se abre su detalle. El botón Atrás vuelve a la lista.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad imita la pantalla "Asientos contables" de PortalWeb (`src/pages/accounting/JournalEntriesPage.vue`), adaptada a Android: mismos datos, textos, etiquetas y mensajes de error. Las tarjetas de la web se presentan como lista de tarjetas y el diálogo de detalle como pantalla. El título está en la barra superior y el cambio entre estados usa un fundido breve.
- La lista muestra solo el historial contable (asientos publicados y revertidos), como el dashboard. Los borradores, que la web muestra en otra pestaña y consulta con otro endpoint, quedan fuera.
- Orden: del más reciente al más antiguo, como en PortalWeb. NexusBack entrega el historial en orden contable ascendente (fecha y número) y Orbit lo invierte.
- Estados con los textos de PortalWeb (`src/constants/accounting.constants.js`): "Publicado" y "Revertido". Orígenes: "Manual", "Factura", "Pago" e "Importación". Fechas como `dd/MM/aaaa`.
- Estados de la lista: carga, contenido, vacío ("Todavía no hay asientos en esta compañía.") y error con reintento. La lista observa la empresa activa y vuelve a consultar al cambiarla, pasando antes por el estado de carga.
- Errores de la lista, como en PortalWeb: 403, "No tenés permiso para consultar los asientos de esta compañía."; otro error, "No se pudieron cargar los asientos. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- El detalle se consulta al abrirlo y muestra número, estado, descripción, fecha contable, origen (con el identificador de origen si existe), moneda y fecha de registro, y luego los movimientos: cuenta (código y nombre), concepto, Debe y Haber. Como en la web, el lado sin importe se muestra con un guion y, si no hay movimientos, "Este asiento no tiene movimientos.".
- Total Debe y Total Haber se muestran al final del detalle, como en la web. Son la suma de los movimientos solo para mostrarla: Orbit no valida el balance ni hace cálculos contables.
- Los importes se muestran con formato argentino (`1.210,00`), como en PortalWeb, a partir del texto decimal que devuelve NexusBack (`ui/common/Formats.kt`).
- Errores del detalle, con reintento: 403, falta de permiso; 404, "El asiento ya no está disponible. Actualizá el listado."; otro error, "No se pudo cargar el detalle. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- Solo se consumen endpoints `GET`.

## Dependencias

Contrato consumido: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md).
Empresa activa: `dto/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).

## Criterios de aceptación

- Se visualizan los asientos de la empresa activa.
- Se puede consultar el detalle de cada asiento.
- Los movimientos muestran correctamente cuentas e importes.
- Se respetan los estados devueltos por el backend.
- No se incorporan operaciones de modificación contable.

## Verificaciones realizadas

- Endpoints probados contra NexusBack local con el usuario de prueba: las tres empresas devuelven un historial de asientos vacío, sin errores de permiso ni de conexión.
- El proyecto compila.
- Pendiente: no se probó en el emulador la sección ni la lista con asientos, ni el detalle, porque las empresas de prueba no tienen asientos. El contrato del detalle se verificó leyendo el código del backend y se probará cuando haya datos.

## Excluidos

- Borradores y la pestaña de estados de PortalWeb.
- Búsquedas y filtros por origen y fechas (#22).
- Creación, edición, publicación y reversión de asientos.
- Referencia "Revierte el asiento" / "Revertido por el asiento" que muestra la web en cada tarjeta: no forma parte del issue.
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.