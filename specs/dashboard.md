# Dashboard de resumen contable (Home)

## Objetivo y alcance

Mostrar en la pantalla de inicio (Home) un resumen contable de la empresa activa: indicadores básicos, los últimos asientos registrados y accesos rápidos a las funcionalidades disponibles en Orbit. Es solo de consulta; no incluye gráficos, filtros ni cálculos contables propios.

## Flujo principal

1. Tras elegir empresa, Orbit abre Home, titulada "Panel de trabajo".
2. Orbit consulta en NexusBack el historial de asientos y los comprobantes de la empresa activa. Mientras espera muestra un estado de carga.
3. Se muestran la empresa activa, la cantidad de asientos, la cantidad de comprobantes y los últimos movimientos.
4. Los accesos rápidos abren Archivos, Comprobantes y Mi perfil (el botón Atrás vuelve a Home) y "Cambiar de empresa" vuelve a la selección de empresa. "Cerrar sesión" se mantiene.

## Decisión de Orbit: comportamientos y estados

- La estructura adapta el panel de PortalWeb (`src/pages/home/HomePage.vue`) a una sola columna con componentes de Material 3: empresa activa, indicadores, últimos movimientos y accesos rápidos. Los colores salen del tema.
- La pantalla observa la empresa activa. Al cambiar de empresa vuelve a consultar, pasando antes por el estado de carga, de modo que nunca muestra datos de la empresa anterior.
- Los indicadores son la cantidad de elementos que devuelven los listados de NexusBack; Orbit no calcula saldos ni importes. Asientos: historial contable (`POSTED` y `REVERSED`, sin borradores). Comprobantes: facturas.
- Últimos movimientos: los 5 asientos más recientes del historial. NexusBack los entrega en orden contable ascendente (fecha y número) y Orbit invierte el orden para mostrar primero el más reciente. Cada uno muestra descripción, número, fecha (`dd/MM/yyyy`) y estado con los mismos textos que PortalWeb: "Publicado" y "Revertido".
- Estados: carga, contenido y error con reintento cuando falla el historial de asientos. Si la empresa no tiene asientos, el contenido muestra "Todavía no hay movimientos contables.".
- Mensajes de error genéricos, como en el panel web: un error devuelto por NexusBack se presenta como "No se pudo cargar el resumen contable." y un fallo de conexión con el mensaje de conexión común de Orbit. En estos casos los listados consumidos no devuelven códigos `NEX-*`.
- Si el listado de comprobantes no responde con éxito (por ejemplo, 404 porque la empresa no tiene perfil fiscal), el indicador muestra "No disponible", sin detallar la causa ni mostrar un 0, y el resto del panel se muestra igual.
- Los accesos rápidos llevan solo a pantallas existentes: Archivos, Comprobantes ([`billing.md`](billing.md)) y Mi perfil. Asientos y reportes se agregarán con sus issues (#19 y #20).
- Los accesos rápidos y "Cerrar sesión" están visibles en todos los estados.

## Dependencias

Contratos consumidos: [`docs/nexusback/accounting.md`](../docs/nexusback/accounting.md) y [`docs/nexusback/billing.md`](../docs/nexusback/billing.md).
Empresa activa: `dto/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).

## Criterios de aceptación

- El dashboard muestra información real de la empresa activa.
- Los indicadores y movimientos se actualizan al cambiar de empresa.
- Los accesos rápidos permiten navegar a sus respectivas pantallas.
- Se manejan correctamente los estados de carga, vacío y error.
- No se modifica la lógica de negocio del backend.

## Verificaciones realizadas

- Endpoints probados contra NexusBack local con el usuario de prueba: las tres empresas devuelven un historial de asientos vacío y 404 en comprobantes por no tener perfil fiscal.
- Emulador: panel de una empresa sin asientos ni perfil fiscal (Asientos 0, Comprobantes "No disponible" y estado vacío), cambio de empresa, botón Atrás después de cambiar de empresa, accesos a Archivos y Mi perfil con regreso a Home, y error de conexión con el backend detenido seguido de un reintento exitoso.
- Pendiente: no se verificó en el emulador el panel con asientos ni con comprobantes, porque las empresas de prueba no tienen asientos ni perfil fiscal.

## Excluidos

- Gráficos, filtros y selección de períodos.
- Pantallas de asientos y reportes (#19 y #20).
- Tipo de actividad y CUIT de la empresa, que el panel web muestra: `CompanyDto` no los incluye.
- Indicadores de vencimientos ("Pulso de gestión" del panel web): no forman parte del issue.