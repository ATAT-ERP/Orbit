# Plan de cuentas (Accounting)

## Objetivo y alcance

Consultar desde Orbit el plan de cuentas de la empresa activa sin entrar a PortalWeb: ver cómo están organizadas las cuentas, encontrar una por código o nombre y ver sus datos. La consulta es el issue #36 y el diseño visual el #37. Es solo de consulta: no incluye crear, editar, activar, desactivar, importar ni exportar cuentas, ni calcular saldos.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Plan de cuentas" abre la pantalla. El botón Atrás vuelve a Home.
2. Orbit consulta las cuentas de la empresa activa. Mientras espera muestra un estado de carga.
3. Se ven las clasificaciones (Activo, Pasivo, Patrimonio neto, Ingresos y Gastos), cada una con su color y su cantidad de cuentas. Al tocar una se abre y se cierra la que estaba abierta.
4. Dentro, las agrupaciones (cuentas con subcuentas, como "Activo corriente") se abren y se cierran al tocarlas; su botón de información abre el detalle. Las demás cuentas abren el detalle al tocarlas.
5. El buscador, arriba, filtra por código o nombre mientras se escribe. Cada resultado muestra su clasificación y, encima del nombre, sus cuentas superiores. Al borrar la búsqueda vuelve el árbol como estaba.
6. El detalle se abre en una hoja inferior y se cierra deslizándola, tocando fuera o con Atrás. La lista queda abierta y en la misma posición.

## Decisión de Orbit: comportamientos y estados

- **Confirmado en NexusBack:** el listado devuelve una lista plana (`id`, `code`, `name`, `account_type`, `is_active`), sin cuenta padre.
- **Decisión de Orbit:** la #37 pide agrupaciones, sangrías y la cuenta padre. Como NexusBack no la informa, los niveles se arman con el código, como en PortalWeb: la cuenta superior es la del mismo tipo cuyo código es el más largo que contiene al de la cuenta por partes (1.1 para 1.1.01; si 1.1 no existe, 1). Sin límite de niveles. Una cuenta sin superior queda en el primer nivel de su clasificación.
- Orden de las clasificaciones: el de PortalWeb (`src/constants/accounting.constants.js`). Un tipo que Orbit no conozca va al final, con su código y un color neutro. Solo aparecen las que tienen cuentas.
- Dentro de cada nivel, las cuentas van por código con sus partes numéricas (1.2 antes que 1.10).
- Una clasificación abierta a la vez. Las agrupaciones abiertas se recuerdan aunque se cierre su clasificación o se busque.
- Búsqueda en el celular sobre todas las cuentas, en cualquier nivel, sin mayúsculas ni acentos. Sin coincidencias: "No se encontraron cuentas con esa búsqueda.". El contador muestra "N cuentas" o "X de N cuentas".
- Diseño (#37): las clasificaciones tienen una franja y un fondo suave con los tonos de PortalWeb (azul Activo, ocre Pasivo, violeta Patrimonio neto, verde Ingresos, rosa Gastos). El color solo identifica la clasificación, nunca saldos ni estados. Las cuentas van en filas compactas con divisor, sin tarjetas; la jerarquía se marca con sangría por nivel y líneas finas. Las agrupaciones van en negrita, con fondo suave y la cantidad de subcuentas; las cuentas finales llevan una flecha que indica que se pueden consultar. "Inactiva" se marca con texto.
- Animaciones: las filas se reacomodan con movimiento al abrir y cerrar, y las flechas giran.
- Detalle: nombre y código destacados con el color de su clasificación; clasificación, cuenta superior (o "Ninguna"), ubicación (clasificación › cuentas superiores), nivel, cantidad de subcuentas y estado. NexusBack no informa la naturaleza (deudora o acreedora), así que no se muestra.
- Estados: carga, contenido, vacío ("Esta compañía todavía no tiene cuentas contables.") y error con reintento. El buscador se habilita cuando hay cuentas.
- Errores, como en PortalWeb: 403, "No tenés permiso para consultar el plan de cuentas de esta compañía."; otro error, "No se pudo cargar el plan de cuentas. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- La pantalla observa la empresa activa: al cambiarla borra la búsqueda, cierra todo, pasa por la carga y consulta la nueva empresa.
- Solo se consume el endpoint `GET` del listado.

## Dependencias

Contrato consumido: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md) (`GET /api/accounting/companies/{company_id}/accounts/`, el mismo que usa el Libro Mayor).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).
Código: `ui/accounting/ChartOfAccountsScreen.kt` y `ui/accounting/ChartOfAccountsViewModel.kt`; los textos de los tipos y el orden por código están en `ui/accounting/AccountingLabels.kt`.

## Criterios de aceptación

- Se accede al plan de cuentas desde el menú lateral y desde Home.
- Se ven las cuentas de la empresa activa por clasificación, con sus niveles y ordenadas por código.
- Cada clasificación se distingue por su color; las agrupaciones se distinguen de las clasificaciones y de las cuentas.
- Clasificaciones y agrupaciones se abren y se cierran con movimiento.
- Se busca por código o por nombre y cada resultado muestra su clasificación y ubicación. Al borrar la búsqueda vuelve el árbol.
- El detalle se ve en una hoja inferior y al cerrarla la lista queda igual.
- Se muestran los estados de carga, error con reintento y vacío.
- Al cambiar de empresa se consultan las cuentas de la nueva.
- No hay forma de modificar cuentas.

## Verificaciones realizadas

- Tests unitarios: `ChartOfAccountsViewModelTest` (árbol por código con una cuenta sin superior directa y un tipo desconocido, vacío, niveles y profundidad, una clasificación abierta a la vez, búsqueda sin acentos con ubicación, búsqueda por código y volver al árbol, sin coincidencias, detalle conservando lo abierto, 403, error de conexión con reintento y cambio de empresa).
- Pendiente: probar en el emulador con el usuario de prueba.

## Excluidos

- Íconos por clasificación: quedan para más adelante, con íconos propios.
- Tema oscuro: Orbit usa un tema claro fijo.
- Filtros por tipo y por estado de la web.
- Alta, edición, activación y desactivación de cuentas.
- Saldos por cuenta: se consultan en Sumas y Saldos ([`reports.md`](reports.md)).