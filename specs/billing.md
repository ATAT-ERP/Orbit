# Comprobantes (Billing)

## Objetivo y alcance

Consultar desde Orbit los comprobantes de la empresa activa registrados en el módulo Billing de NexusBack, facturas y notas de crédito, y su detalle. Es solo de consulta: no incluye emisión, edición ni anulación ni representación PDF. Los filtros de la lista se agregaron en el issue #22.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Comprobantes" abre la lista. El botón Atrás vuelve a Home.
2. Orbit consulta las facturas y las notas de crédito de la empresa activa. Mientras espera muestra un estado de carga.
3. Cada comprobante muestra tipo, número, fecha de emisión, receptor, total y estado.
4. Al tocar un comprobante se abre su detalle. El botón Atrás vuelve a la lista.
5. El panel "Filtros", arriba de la lista, se abre y se cierra al tocarlo. Buscar aplica los filtros cargados y Limpiar filtros recupera la lista completa.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad imita la pantalla "Comprobantes" de PortalWeb (`src/pages/billing/InvoicesPage.vue`), adaptada a Android: mismos documentos, datos, textos, etiquetas y mensajes de error. La tabla se presenta como lista de tarjetas (tipo, número, fecha y receptor, con el total y el estado a la derecha) y el diálogo de detalle como pantalla, con cada grupo de datos en una tarjeta. El título está en la barra superior.
- Facturas y notas de crédito se muestran en una sola lista ordenada por fecha de creación e id, del más reciente al más antiguo, como en PortalWeb.
- Número: la factura muestra su número formateado; la nota de crédito, el número de su punto de venta y su correlativo, para lo cual se consultan los puntos de venta (si no se encuentra, se muestra "ID" y el identificador). Los borradores muestran "Sin número".
- Las fechas se muestran como `dd/MM/aaaa`, y "—" cuando no existen. Estados: "Borrador", "Emitida" y "Cancelada". Los importes se muestran con formato argentino (`1.210,00`), igual que en las pantallas contables de PortalWeb y en el resto de Orbit, a partir del texto decimal que devuelve NexusBack y sin recalcularlos (`ui/common/Formats.kt`). La pantalla de comprobantes de PortalWeb los muestra sin formato.
- El tipo y el concepto de la factura llegan como texto desde NexusBack. El tipo de nota de crédito, el tipo de documento, la condición de IVA, la alícuota y el tratamiento fiscal se traducen con las mismas tablas de PortalWeb (`src/constants/billing.constants.js`), que coinciden con los enums de NexusBack.
- Estados de la lista: carga, contenido, vacío ("No se encontraron comprobantes.", también cuando ningún comprobante coincide con los filtros) y error con reintento. La lista observa la empresa activa y vuelve a consultar al cambiarla.
- Errores de la lista, como en PortalWeb: por cada listado que falla se muestra "No se pudieron cargar facturas." o "No se pudieron cargar notas de crédito." seguido del motivo. 403: falta de permiso para consultar la compañía. 404: la compañía necesita un perfil fiscal para consultar sus comprobantes. Otro error: "Intentá nuevamente.". Un fallo de conexión usa el mensaje de conexión común de Orbit. Si falla solo la consulta de puntos de venta, la lista se muestra igual.
- El detalle se vuelve a consultar al abrirlo. Factura: datos generales, receptor, emisor, ítems, tributos e importes. Nota de crédito: datos generales con receptor y emisor, facturas asociadas, ítems (consultados aparte) e importes.
- Errores del detalle, con reintento: 403, falta de permiso; 404, "No se encontró el recurso solicitado."; otro error, "No se pudo cargar el detalle. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- Solo se consumen endpoints `GET`.

## Filtros (#22)

- Los mismos de PortalWeb: Tipo de documento (Todos, Facturas, Notas de crédito), Receptor (nombre o documento), Número, Estado, Tipo de comprobante, Punto de venta (solo con Facturas) y Desde/Hasta, que usan la fecha de emisión. Van en un panel plegable que indica cuántos filtros hay cargados ("Filtros (2)"); filtros y resultados se desplazan juntos.
- Como en la web, se filtra en Orbit sobre las listas completas: NexusBack no pagina estos listados y el de notas de crédito no acepta filtros. Filtrar no vuelve a consultar el backend ni cambia datos guardados.
- Mientras haya cambios sin aplicar se muestra "Seleccioná Buscar para aplicar los filtros."; si no, la aclaración "Los filtros de fecha usan la fecha de emisión.". Cambiar el tipo de documento limpia los demás filtros y se aplica enseguida. Cambiar de empresa borra los filtros.
- Receptor: busca en el nombre y el número de documento sin distinguir mayúsculas. Número: con Facturas acepta el correlativo o el punto de venta y el correlativo separados por guion (`00001-00000015`); en los demás casos, solo el correlativo. Si no cumple el formato no se filtra y se avisa en el campo con el mensaje de la web ("Ingresá un correlativo o punto de venta y correlativo separados por guion." o "Ingresá un correlativo de hasta 8 dígitos."). Con un rango de fechas quedan fuera los comprobantes sin fecha de emisión (borradores).
- Opciones con los textos de la web: estados "Borrador", "Emitida" y "Cancelada"; tipos "Factura A/B/C" y "Nota de crédito A/B/C" según el tipo de documento elegido; puntos de venta por su número. Si no se pudieron cargar los puntos de venta, su selector queda deshabilitado.
- Diferencias con la web: panel plegable en lugar del formulario; el aviso del número aparece en el campo y no en lugar de la tabla; Buscar no vuelve a pedir los comprobantes (se actualizan con Reintentar o al volver a abrir la pantalla); el botón dice "Limpiar filtros", como en Reportes y Asientos, en lugar de "Limpiar".

## Dependencias

Contrato consumido: [`docs/nexusback/billing.md`](../docs/nexusback/billing.md).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).
Componentes de filtros compartidos: `ui/common/FilterFields.kt` y `ui/common/ListStates.kt`.

## Criterios de aceptación

- Se listan los comprobantes de la empresa seleccionada.
- Se puede consultar el detalle de un comprobante.
- Los importes, fechas y estados se representan correctamente.
- Se manejan respuestas vacías y errores de conexión.
- La funcionalidad es exclusivamente de consulta.
- Los filtros se aplican, se pueden limpiar para recuperar el listado completo y, sin coincidencias, se muestra el estado vacío (#22).

## Verificaciones realizadas

- Emulador: acceso desde Home, empresa sin perfil fiscal (mensaje de PortalWeb para facturas y notas de crédito, con reintento) y regreso a Home con el botón Atrás.
- Emulador (#22): panel de filtros (abrir y cerrar, contador), Punto de venta y tipos de comprobante según el tipo de documento, aviso de número inválido, aviso de cambios sin aplicar y Limpiar filtros, con la empresa sin perfil fiscal.
- Tests unitarios de los filtros (#22): `InvoicesViewModelTest` (orden sin filtros, tipo de documento, aplicación al buscar, receptor, número con y sin punto de venta, aviso de número inválido, punto de venta, fechas, tipo de comprobante, vacío y limpiar, sin nuevas consultas al backend y cambio de empresa).
- Pendiente: no se verificaron en el emulador la lista con comprobantes ni el detalle de una factura o una nota de crédito, porque las empresas de prueba no tienen perfil fiscal ni comprobantes. Además, la base local tiene pendientes dos migraciones de billing que pueden afectar estos listados cuando haya datos.

## Excluidos

- Representación PDF: consulta, generación y descarga.
- Emisión, edición y anulación de comprobantes (#25 y #26).
- Cierre de sesión automático ante `NEX-USR-010`, que PortalWeb hace en esta pantalla: Orbit todavía no lo implementa en ninguna pantalla.