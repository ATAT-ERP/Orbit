# Plan de cuentas (Accounting)

## Objetivo y alcance

Consultar desde Orbit el plan de cuentas de la empresa activa sin entrar a PortalWeb: ver cómo están organizadas las cuentas, encontrar una por código o nombre y ver sus datos (issue #36). Es solo de consulta: no incluye crear, editar, activar, desactivar, importar ni exportar cuentas, ni calcular saldos. El diseño visual detallado queda para el issue #37.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Plan de cuentas" abre la pantalla. El botón Atrás vuelve a Home.
2. Orbit consulta las cuentas de la empresa activa. Mientras espera muestra un estado de carga.
3. Las cuentas aparecen agrupadas por tipo (Activo, Pasivo, Patrimonio neto, Ingresos y Gastos). Cada grupo muestra su nombre y cuántas cuentas tiene, y se abre o se cierra al tocarlo.
4. El campo de búsqueda filtra por código o nombre mientras se escribe. Los resultados quedan dentro de su grupo, que se ve abierto. Al borrar la búsqueda vuelve el árbol con los grupos abiertos o cerrados como estaban.
5. Al tocar una cuenta se abre su detalle en una hoja inferior. Se cierra deslizándola, tocando fuera o con Atrás.

## Decisión de Orbit: comportamientos y estados

- **Confirmado en NexusBack:** el listado devuelve una lista plana (`id`, `code`, `name`, `account_type`, `is_active`), sin cuenta padre. Como el issue pide no deducir jerarquías a partir de los códigos, el único nivel que arma Orbit es el tipo de cuenta que informa el backend. PortalWeb sí arma niveles con los puntos del código; Orbit no lo hace.
- Orden de los grupos: el de PortalWeb (`src/constants/accounting.constants.js`): Activo, Pasivo, Patrimonio neto, Ingresos y Gastos. Un tipo que Orbit no conozca se muestra al final con su código. Solo aparecen los grupos que tienen cuentas.
- Dentro de cada grupo las cuentas se ordenan por código con sus partes numéricas (1.2 antes que 1.10), igual que en la web y en el selector de cuentas del Libro Mayor.
- Al abrir la pantalla todos los grupos están cerrados. La búsqueda no cambia qué grupos están abiertos: mientras se busca se ven abiertos todos los que tienen resultados, y al borrarla vuelven a su estado.
- Búsqueda en el celular sobre la lista completa, sin mayúsculas ni acentos (como la web): "credito" encuentra "Crédito". Sin coincidencias: "No se encontraron cuentas con esa búsqueda.". El contador muestra "N cuentas" o, al buscar, "X de N cuentas".
- Cada cuenta muestra nombre y código; si está inactiva, la marca "Inactiva".
- Detalle: nombre, código, tipo de cuenta y estado ("Activa" o "Inactiva").
- Estados: carga, contenido, vacío ("Esta compañía todavía no tiene cuentas contables.", como en la web) y error con reintento. El campo de búsqueda se habilita cuando hay cuentas.
- Errores, como en PortalWeb: 403, "No tenés permiso para consultar el plan de cuentas de esta compañía."; otro error, "No se pudo cargar el plan de cuentas. Intentá nuevamente."; fallo de conexión, mensaje común de Orbit.
- La pantalla observa la empresa activa: al cambiarla borra la búsqueda, cierra los grupos y el detalle, pasa por la carga y consulta la nueva empresa.
- Solo se consume el endpoint `GET` del listado.

## Dependencias

Contrato consumido: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md) (`GET /api/accounting/companies/{company_id}/accounts/`, el mismo que usa el Libro Mayor).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).
Acceso desde el menú lateral ([`navigation.md`](navigation.md)) y desde Home ([`dashboard.md`](dashboard.md)).
Código: `ui/accounting/ChartOfAccountsScreen.kt` y `ui/accounting/ChartOfAccountsViewModel.kt`; los textos de los tipos y el orden por código están en `ui/accounting/AccountingLabels.kt`.

## Criterios de aceptación

- Se accede al plan de cuentas desde el menú lateral y desde Home.
- Se ven las cuentas de la empresa activa, agrupadas por tipo y ordenadas por código.
- Los grupos se abren y se cierran.
- Se busca por código o por nombre y cada resultado aparece dentro de su grupo.
- Al borrar la búsqueda vuelve el árbol original.
- Se ve el detalle de una cuenta.
- Se muestran los estados de carga, error con reintento y vacío.
- Al cambiar de empresa se consultan las cuentas de la nueva.
- No hay forma de modificar cuentas.

## Verificaciones realizadas

- Tests unitarios: `ChartOfAccountsViewModelTest` (agrupación y orden, vacío, abrir y cerrar grupos, búsqueda por nombre sin acentos y por código, limpiar la búsqueda, sin coincidencias, detalle, 403, error de conexión con reintento y cambio de empresa).
- Pendiente: compilar, correr los tests y probar en el emulador con el usuario de prueba.

## Excluidos

- Niveles armados a partir de los puntos del código, como hace PortalWeb (ver la decisión de arriba).
- Filtros por tipo y por estado de la web: el agrupado por tipo y la marca "Inactiva" cubren la consulta rápida.
- Alta, edición, activación y desactivación de cuentas.
- Saldos por cuenta: se consultan en Sumas y Saldos ([`reports.md`](reports.md)).
- Colores por tipo, sangrías, animaciones y diseño de la hoja de detalle: issue #37.