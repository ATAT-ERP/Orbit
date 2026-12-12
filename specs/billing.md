# Comprobantes (Billing)

## Objetivo y alcance

Consultar desde Orbit los comprobantes de la empresa activa registrados en el módulo Billing de NexusBack, facturas y notas de crédito, y su detalle. Es solo de consulta: no incluye emisión, edición ni anulación, representación PDF, búsquedas ni filtros.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Comprobantes" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta las facturas y las notas de crédito de la empresa activa. Mientras espera muestra un estado de carga.
3. Cada comprobante muestra tipo, número, fecha de emisión, receptor, total y estado.
4. Al tocar un comprobante se abre su detalle. El botón Atrás vuelve a la lista.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad imita la pantalla "Comprobantes" de PortalWeb (`src/pages/billing/InvoicesPage.vue`), adaptada a Android: mismos documentos, datos, textos, etiquetas y mensajes de error. La tabla se presenta como lista de tarjetas (tipo, número, fecha y receptor, con el total y el estado a la derecha) y el diálogo de detalle como pantalla, con cada grupo de datos en una tarjeta. El título está en la barra superior y el cambio entre estados usa un fundido breve.
- Facturas y notas de crédito se muestran en una sola lista ordenada por fecha de creación e id, del más reciente al más antiguo, como en PortalWeb.
- Número: la factura muestra su número formateado; la nota de crédito, el número de su punto de venta y su correlativo, para lo cual se consultan los puntos de venta (si no se encuentra, se muestra "ID" y el identificador). Los borradores muestran "Sin número".
- Las fechas se muestran como `dd/MM/aaaa`, y "—" cuando no existen. Estados: "Borrador", "Emitida" y "Cancelada". Los importes se muestran con formato argentino (`1.210,00`), igual que en las pantallas contables de PortalWeb y en el resto de Orbit, a partir del texto decimal que devuelve NexusBack y sin recalcularlos (`ui/common/Formats.kt`). La pantalla de comprobantes de PortalWeb los muestra sin formato.
- El tipo y el concepto de la factura llegan como texto desde NexusBack. El tipo de nota de crédito, el tipo de documento, la condición de IVA, la alícuota y el tratamiento fiscal se traducen con las mismas tablas de PortalWeb (`src/constants/billing.constants.js`), que coinciden con los enums de NexusBack.
- Estados de la lista: carga, contenido, vacío ("No se encontraron comprobantes.") y error con reintento. La lista observa la empresa activa y vuelve a consultar al cambiarla.
- Errores de la lista, como en PortalWeb: por cada listado que falla se muestra "No se pudieron cargar facturas." o "No se pudieron cargar notas de crédito." seguido del motivo. 403: falta de permiso para consultar la compañía. 404: la compañía necesita un perfil fiscal para consultar sus comprobantes. Otro error: "Intentá nuevamente.". Un fallo de conexión usa el mensaje de conexión común de Orbit. Si falla solo la consulta de puntos de venta, la lista se muestra igual.
- El detalle se vuelve a consultar al abrirlo. Factura: datos generales, receptor, emisor, ítems, tributos e importes. Nota de crédito: datos generales con receptor y emisor, facturas asociadas, ítems (consultados aparte) e importes.
- Errores del detalle, con reintento: 403, falta de permiso; 404, "No se encontró el recurso solicitado."; otro error, "No se pudo cargar el detalle. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- Solo se consumen endpoints `GET`.

## Dependencias

Contrato consumido: [`docs/nexusback/billing.md`](../docs/nexusback/billing.md).
Empresa activa: `dto/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).

## Criterios de aceptación

- Se listan los comprobantes de la empresa seleccionada.
- Se puede consultar el detalle de un comprobante.
- Los importes, fechas y estados se representan correctamente.
- Se manejan respuestas vacías y errores de conexión.
- La funcionalidad es exclusivamente de consulta.

## Verificaciones realizadas

- Emulador: acceso desde Home, empresa sin perfil fiscal (mensaje de PortalWeb para facturas y notas de crédito, con reintento) y regreso a Home con el botón Atrás.
- Pendiente: no se verificaron en el emulador la lista con comprobantes ni el detalle de una factura o una nota de crédito, porque las empresas de prueba no tienen perfil fiscal ni comprobantes. Además, la base local tiene pendientes dos migraciones de billing que pueden afectar estos listados cuando haya datos.

## Excluidos

- Búsquedas y filtros, incluido el selector de tipo de documento de PortalWeb (#22).
- Representación PDF: consulta, generación y descarga.
- Emisión, edición y anulación de comprobantes (#25 y #26).
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.