# Dashboard de resumen contable (Home)

## Objetivo y alcance

Mostrar en la pantalla de inicio (Home) un resumen contable de la empresa activa: indicadores básicos, los últimos asientos registrados, un resumen de sus vencimientos (#35) y accesos rápidos a las funcionalidades disponibles en Orbit. Es solo de consulta; no incluye gráficos, filtros ni cálculos contables propios.

## Flujo principal

1. Tras elegir empresa, Orbit abre Home, titulada "Panel de trabajo".
2. Orbit consulta en NexusBack el historial de asientos y los comprobantes de la empresa activa. Mientras espera muestra un estado de carga.
3. Se muestran la empresa activa, la cantidad de asientos, la cantidad de comprobantes y los últimos movimientos.
4. Después de los indicadores, antes de los últimos movimientos, la sección "Vencimientos" resume los atrasados, los pendientes y los próximos, con los tres próximos vencimientos; "Ver vencimientos" abre la sección.
5. Los accesos rápidos abren Archivos, Comprobantes, Asientos contables, Plan de cuentas, Reportes contables y Vencimientos (el botón Atrás vuelve a Home). Mi perfil, el cambio de empresa y el cierre de sesión están en el menú lateral ([`navigation.md`](navigation.md)).

## Decisión de Orbit: comportamientos y estados

- La estructura adapta el panel de PortalWeb (`src/pages/home/HomePage.vue`) a una sola columna con componentes de Material 3: empresa activa, indicadores, últimos movimientos y accesos rápidos, en tarjetas blancas con borde y con íconos, como los paneles de la web. El título "Panel de trabajo" está en la barra superior. Los colores salen del tema.
- La pantalla observa la empresa activa. Al cambiar de empresa vuelve a consultar, pasando antes por el estado de carga, de modo que nunca muestra datos de la empresa anterior.
- Los indicadores son la cantidad de elementos que devuelven los listados de NexusBack; Orbit no calcula saldos ni importes. Asientos: historial contable (`POSTED` y `REVERSED`, sin borradores). Comprobantes: facturas.
- Últimos movimientos: los 5 asientos más recientes del historial. NexusBack los entrega en orden contable ascendente (fecha y número) y Orbit invierte el orden para mostrar primero el más reciente. Cada uno muestra descripción, número, fecha (`dd/MM/yyyy`) y estado con los mismos textos que PortalWeb: "Publicado" y "Revertido".
- Estados: carga, contenido y error con reintento cuando falla el historial de asientos; el cambio entre ellos usa un fundido breve. Si la empresa no tiene asientos, el contenido muestra "Todavía no hay movimientos contables.".
- Mensajes de error genéricos, como en el panel web: un error devuelto por NexusBack se presenta como "No se pudo cargar el resumen contable." y un fallo de conexión con el mensaje de conexión común de Orbit. En estos casos los listados consumidos no devuelven códigos `NEX-*`.
- Si el listado de comprobantes no responde con éxito (por ejemplo, 404 porque la empresa no tiene perfil fiscal), el indicador muestra "No disponible", sin detallar la causa ni mostrar un 0, y el resto del panel se muestra igual.
- Los accesos rápidos llevan solo a secciones existentes: Archivos, Comprobantes ([`billing.md`](billing.md)), Asientos contables ([`accounting.md`](accounting.md)), Plan de cuentas ([`chart-of-accounts.md`](chart-of-accounts.md)), Reportes contables ([`reports.md`](reports.md)) y Vencimientos ([`deadlines.md`](deadlines.md)), como filas con ícono, nombre y flecha. Mi perfil, "Cambiar de empresa" y "Cerrar sesión" dejaron de estar en Home porque el menú lateral ya los ofrece en todas las secciones.
- Los accesos rápidos están visibles en todos los estados.

## Vencimientos en el inicio (#35)

- Adapta el "Pulso de gestión" del panel web a la empresa activa (la web lo muestra para todas las empresas del usuario): un aviso con la cantidad de vencimientos atrasados y "Requieren tu atención", en rojo, o "Todo al día", en verde; las cantidades "Pendientes" y "Próximos 7 días", y los tres próximos vencimientos pendientes con nombre, fecha y estado.
- Las cantidades salen de la lista completa de vencimientos de la empresa que devuelve NexusBack, sin paginación. Pendientes: tareas con estado pendiente (incluye atrasadas y próximas). Atrasados y próximos: las marcas `overdue` y `due_soon` del backend; "próximo" es una tarea pendiente que vence entre hoy y los próximos siete días.
- Los tres próximos son los primeros pendientes en el orden por fecha del backend, así que primero aparecen los atrasados. Sin pendientes: "No hay vencimientos pendientes.".
- El aviso, cada próximo vencimiento y "Ver vencimientos" abren la sección Vencimientos ([`deadlines.md`](deadlines.md)).
- La sección tiene su propia carga y su propio error ("No se pudieron cargar los vencimientos." o el mensaje de conexión, con reintento): si falla, el resto del inicio se muestra igual.
- Se actualiza cada vez que se muestra el inicio, por ejemplo al volver después de completar una tarea, y al cambiar de empresa. Mientras se actualiza se siguen viendo los datos anteriores.

## Dependencias

Contratos consumidos: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md), [`docs/nexusback/billing.md`](../docs/nexusback/billing.md) y [`docs/nexusback/deadlines.md`](../docs/nexusback/deadlines.md).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).

## Criterios de aceptación

- El dashboard muestra información real de la empresa activa.
- Los indicadores y movimientos se actualizan al cambiar de empresa.
- Los accesos rápidos permiten navegar a sus respectivas pantallas.
- Se manejan correctamente los estados de carga, vacío y error.
- No se modifica la lógica de negocio del backend.
- La sección de vencimientos muestra un resumen correcto, los próximos en orden, se actualiza según el flujo existente y sus errores no afectan al resto del inicio (#35).

## Verificaciones realizadas

- Endpoints probados contra NexusBack local con el usuario de prueba: las tres empresas devuelven un historial de asientos vacío y 404 en comprobantes por no tener perfil fiscal.
- Emulador: panel de una empresa sin asientos ni perfil fiscal (Asientos 0, Comprobantes "No disponible" y estado vacío), cambio de empresa, botón Atrás después de cambiar de empresa, accesos a Archivos y Mi perfil con regreso a Home, y error de conexión con el backend detenido seguido de un reintento exitoso.
- Pendiente: no se verificó en el emulador el panel con asientos ni con comprobantes, porque las empresas de prueba no tienen asientos ni perfil fiscal.
- Tests unitarios (#35): `HomeViewModelTest` (cantidades de atrasados, pendientes y próximos, los tres próximos sin completados, resumen en cero, error de vencimientos sin afectar el resumen contable y actualización al volver).
- Emulador (#35), con los datos de prueba: aviso de atrasados y "Todo al día", cantidades, próximos vencimientos, acceso a Vencimientos, actualización al volver después de completar una tarea y cambio entre las tres empresas.

## Excluidos

- Gráficos, filtros y selección de períodos.
- Tipo de actividad y CUIT de la empresa activa, que el panel web muestra: no forman parte de los issues del inicio.
- Cantidad de clientes del "Pulso de gestión" de la web: Orbit trabaja con la empresa activa.
- Notificaciones push y recordatorios de vencimientos.