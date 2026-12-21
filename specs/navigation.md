# Navegación

## Objetivo y alcance

Proveer la navegación principal de Orbit: el destino inicial según el estado de sesión, el paso por la selección de empresa y el movimiento entre las secciones disponibles mediante una barra superior y un menú lateral, evitando el acceso a contenido protegido sin sesión válida. El contenido de cada sección se describe en su propia spec.

## Decisión de Orbit: flujo y estados

1. Al abrir Orbit, mientras se restaura la sesión, se muestra un estado de carga simple y no se presenta ninguna pantalla de contenido.
2. Si no hay sesión válida, la navegación arranca en Login. Si hay sesión pero no empresa activa, arranca en la selección de empresa ([`company.md`](company.md)); con ambas, en Home.
3. Al loguearse correctamente se navega a la selección de empresa y se elimina Login del historial. Al elegir empresa se navega a Home y se elimina la selección del historial.
4. Las secciones (Home, Archivos, Comprobantes, Asientos contables, Plan de cuentas, Reportes contables, Vencimientos y Mi perfil) muestran una barra superior con el título de la pantalla y el botón de menú. El menú lateral también se abre deslizando desde el borde izquierdo, y se cierra con su botón de cerrar, tocando fuera de él, deslizándolo o con Atrás.
5. Al abrir una sección desde el menú o desde los accesos de Home, Home queda debajo en el historial: el botón Atrás vuelve a Home. Elegir la sección en la que ya se está no la abre de nuevo.
6. El detalle de un comprobante o de un asiento y la pantalla "Subir documento" muestran la barra con el botón Volver en lugar del menú, y el menú no se puede deslizar. Atrás vuelve a la lista.
7. Cambiar de empresa vuelve a la selección de empresa y saca Home del historial.
8. Al cerrar sesión, se navega a Login y se limpia todo el historial de navegación (no se puede volver a una pantalla protegida con el botón Atrás).

## Menú lateral

- Adapta el menú lateral de PortalWeb (`src/components/layout/AppLayout.vue`) con sus colores: fondo oscuro, opciones no seleccionadas en blanco atenuado y la opción actual resaltada.
- Arriba: el logo y el nombre de la app, y el botón de cerrar; debajo, la empresa activa, que al tocarla lleva a la selección de empresa.
- En el medio, las secciones en el mismo orden que el menú de PortalWeb: Inicio, Archivos, Vencimientos ([`deadlines.md`](deadlines.md)), Plan de cuentas ([`chart-of-accounts.md`](chart-of-accounts.md)), Asientos contables ([`accounting.md`](accounting.md)), Reportes contables ([`reports.md`](reports.md)) y Comprobantes. Abajo: Mi perfil, Cerrar sesión y "Seguinos" con las redes de A.T.A.T., las mismas del login ([`auth.md`](auth.md)).
- Los íconos de las secciones son los mismos de la web (Lucide), definidos en `ui/common/AtatIcons.kt`; también se usan en los accesos rápidos de Inicio.
- Solo incluye pantallas existentes. Se mantienen los nombres que Orbit ya usa ("Archivos" y "Mi perfil") en lugar de "Cloud" y "Mi cuenta" de la web.
- Login y la selección de empresa no muestran barra ni menú.
- En Vencimientos, la barra superior suma el engranaje de los recordatorios ([`deadlines.md`](deadlines.md)).

## Organización

- Las rutas están centralizadas en `ui/navigation/AppRoutes.kt` (objeto `Routes`).
- El grafo de navegación, la barra superior y el menú lateral están en `ui/navigation/AppNavigation.kt`, usando Navigation Compose y los componentes de Material 3. El contenido del menú está en `ui/navigation/AppDrawer.kt`.
- `MainActivity` es el punto de entrada: observa el estado de sesión y decide el destino inicial.

## Criterios de aceptación

- La app inicia en Login sin sesión, en la selección de empresa sin empresa activa y en Home con ambas.
- No se accede a pantallas protegidas sin sesión válida.
- El menú lateral permite llegar a todas las secciones existentes, cambiar de empresa y cerrar sesión.
- El botón Atrás respeta el historial: no vuelve a Login tras loguearse, vuelve a Home desde una sección y no vuelve a contenido protegido tras cerrar sesión.
- El proyecto compila.
