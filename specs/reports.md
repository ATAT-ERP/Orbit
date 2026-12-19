# Reportes contables (Accounting)

## Objetivo y alcance

Consultar desde Orbit los libros y balances de la empresa activa que calcula el módulo Accounting de NexusBack: Libro Diario, Libro Mayor de una cuenta y Sumas y Saldos. Es solo de consulta, con los filtros de fecha que admite el backend. No incluye exportación CSV, gráficos ni cálculos contables propios.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Reportes contables" abre la pantalla "Libros y balances". El botón Atrás vuelve a Home.
2. La pantalla abre en el Libro Diario y lo consulta sin fechas, es decir, sobre todo el historial.
3. Las pestañas Libro Diario, Libro Mayor y Sumas y Saldos cambian de reporte; cada cambio consulta el reporte elegido con las fechas cargadas.
4. Desde y Hasta se eligen con el calendario de Material 3. Buscar consulta con esas fechas y Limpiar filtros las borra y vuelve a consultar.
5. En el Libro Mayor, Orbit carga el plan de cuentas al abrir la pestaña. Se elige la cuenta en el selector y el reporte se consulta al presionar Buscar.

## Decisión de Orbit: comportamientos y estados

- La funcionalidad imita la pantalla "Libros y balances" de PortalWeb (`src/pages/accounting/AccountingReportsPage.vue`), adaptada a Android: mismos reportes, filtros, textos y mensajes de error. El título está en la barra superior; las pestañas quedan fijas y los filtros se desplazan junto con los resultados para dejar más lugar a los datos.
- Las fechas se envían como `accounting_date_from` y `accounting_date_to` (`AAAA-MM-DD`) solo si están cargadas, y se muestran como `dd/MM/aaaa`. Orbit no valida el rango: si el backend rechaza una fecha se muestra su error.
- Como en la web, elegir una cuenta no consulta el Libro Mayor: hay que presionar Buscar. Mientras tanto se informa qué falta: "Seleccioná una cuenta y luego Buscar para consultar su Libro Mayor." o "Presioná Buscar para consultar el Libro Mayor de la cuenta seleccionada.". Las cuentas se muestran como "código · nombre", ordenadas por código con sus partes numéricas (1.2 antes que 1.10), como en la web.
- Cada resultado muestra su título y la cantidad: "Asientos contables" (asientos), "Movimientos de la cuenta" (movimientos) y "Saldos por cuenta" (cuentas).
- Libro Diario: una tarjeta desplegable por asiento con número, fecha, descripción y cantidad de movimientos. Al desplegarla muestra los movimientos con la misma tarjeta del detalle de asiento ([`accounting.md`](accounting.md)) y Total Debe y Total Haber.
- Libro Mayor: un resumen con la cuenta consultada, Debe y Haber del período y el saldo acumulado al último movimiento, y una tarjeta por movimiento con número de asiento, fecha, descripción, Debe, Haber y saldo.
- Sumas y Saldos: una tarjeta por cuenta con nombre, código, Debe, Haber y saldo, en lugar de la tabla de la web, para que se lea en pantallas angostas.
- Los saldos son los que calcula NexusBack. Los totales de Debe y Haber del Diario y del Mayor son sumas solo para mostrar, como en la web.
- Importes con formato argentino (`1.210,00`), a partir del texto decimal que devuelve NexusBack (`ui/common/Formats.kt`).
- Estados con los textos de la web: "Cargando reporte..." y "Cargando cuentas...". Vacíos: "No hay asientos para el período seleccionado.", "La cuenta no tiene movimientos en el período seleccionado.", "No hay cuentas con movimientos en el período seleccionado." y, sin cuentas, "No hay cuentas disponibles para consultar el Libro Mayor.".
- Errores del reporte, con reintento: 400, "Revisá las fechas ingresadas e intentá nuevamente."; 403, "No tenés permiso para consultar los reportes de esta compañía."; 404, "La cuenta seleccionada ya no existe. Elegí otra cuenta."; otro error, "No se pudo cargar el reporte. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- Errores de las cuentas, con reintento: 403, "No tenés permiso para consultar las cuentas de esta compañía."; otro error, "No se pudieron cargar las cuentas. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- La pantalla observa la empresa activa: al cambiarla se descartan las cuentas y la cuenta elegida y se vuelve a consultar el reporte. Si se pide un reporte antes de que llegue el anterior, el anterior se cancela para no mostrar un resultado viejo.
- Solo se consumen endpoints `GET`.

### Diferencias con la web

- En los movimientos del Libro Diario el lado sin importe se muestra con un guion, como en el detalle de asiento de Orbit; la web muestra `0,00`.
- Sumas y Saldos muestra los importes con formato argentino; la web los muestra tal como llegan del backend.
- Sin cuentas no se ofrece "Ir a Plan de cuentas": Orbit no tiene esa pantalla.
- El selector de cuenta no tiene buscador.

## Dependencias

Contrato consumido: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md) (plan de cuentas y reportes).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).

## Criterios de aceptación

- Se puede seleccionar y consultar cada reporte.
- Los resultados corresponden a la empresa activa.
- Los filtros admitidos funcionan.
- Los importes y saldos se muestran claros.
- Se manejan errores y resultados vacíos.

## Verificaciones realizadas

- Endpoints probados contra NexusBack local con el usuario de prueba: las tres empresas devuelven el plan de cuentas, el Libro Diario y Sumas y Saldos vacíos, sin errores de permiso ni de conexión.
- El proyecto compila. En el emulador se probaron el acceso desde el menú y desde Home, las pestañas, el calendario, Buscar, Limpiar filtros y los estados vacíos.
- Pendiente: no se probaron los reportes con datos ni el Libro Mayor de una cuenta, porque las empresas de prueba no tienen cuentas ni asientos. Esos contratos se verificaron leyendo el código del backend y se probarán cuando haya datos.

## Excluidos

- Exportación CSV de los reportes.
- Gráficos.
- Recalcular saldos o validar el balance en Orbit.
- Filtros que el backend no admite en los reportes.