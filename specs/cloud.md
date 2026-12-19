# Archivos (Cloud)

## Objetivo y alcance

Permitir que el usuario autenticado consulte, descargue y cargue los archivos de su empresa activa desde Orbit, usando el módulo Cloud de NexusBack. La carga desde el dispositivo se agregó en el issue #21. La búsqueda por nombre se agregó en el issue #22. No incluye edición, borrado, categorías ni visores de PDF, Excel u otros formatos.

## Flujo principal

1. Desde el menú lateral o desde el acceso rápido de Home, "Archivos" abre la pantalla. El botón Atrás de Android vuelve a Home.
2. Orbit consulta los archivos de la empresa activa en NexusBack. Mientras espera muestra un estado de carga; si la consulta falla, muestra el error y permite reintentar.
3. Cada archivo se presenta con su nombre, su tamaño y su fecha de creación.
4. Al tocar un archivo, Orbit pide la URL de descarga a NexusBack y delega la descarga al sistema Android, que guarda el archivo en la carpeta Descargas.
5. La pantalla informa el inicio de la descarga, o el error si no pudo prepararse.

## Carga de documentos (#21)

1. En Archivos, el botón flotante "Subir documento" abre la pantalla "Subir documento". La barra muestra la flecha para volver; Atrás vuelve a Archivos sin cambios.
2. La pantalla muestra la compañía activa donde se guarda el documento, el botón "Elegir archivo", la ayuda "PDF, JPG, PNG, DOCX o XLSX. Máximo 6 MiB.", el nombre opcional y el botón "Subir documento".
3. "Elegir archivo" abre el selector de documentos de Android (`OpenDocument`), filtrado a los cinco tipos que acepta NexusBack. Al elegir uno se muestran su nombre y su tamaño, y el botón pasa a "Cambiar archivo".
4. Al subir, el botón muestra "Subiendo..." con un indicador de carga, y la pantalla queda deshabilitada hasta la respuesta.
5. Si la carga sale bien, Orbit vuelve a Archivos, recarga el listado y muestra "Documento cargado correctamente.". Si falla, el error se muestra en la misma pantalla y se puede reintentar sin volver a elegir el archivo.

### Decisión de Orbit en la carga

- Igual que la web, Orbit rechaza al elegirlo un archivo de más de 6 MiB ("El archivo no puede superar los 6 MiB."), sin leer su contenido ni enviarlo. Sin archivo elegido se muestra "Seleccioná un archivo para continuar.".
- El nombre se envía sin espacios al principio ni al final; si queda vacío no se envía y NexusBack usa el nombre del archivo. Un nombre de más de 255 caracteres se marca en el campo ("Máximo 255 caracteres.") porque el mensaje del backend llega en inglés.
- Errores: con `NEX-DOC-001` se muestra el motivo que manda NexusBack en `errors` (por ejemplo "El tipo de archivo no está permitido."); `NEX-DOC-002`, el mismo mensaje de falta de acceso que el listado; un 403 sin código (empresa inactiva), "No tenés permiso para subir documentos en esta compañía."; `NEX-DOC-003` y otros errores con código, el mensaje del backend; un error sin código, "No se pudo cargar el documento. Intentá nuevamente."; un fallo de conexión, el mensaje de conexión habitual. Si Android no puede leer el archivo elegido: "No se pudo leer el archivo. Intentá nuevamente.".
- El archivo se lee en memoria fuera del hilo principal y se envía con su nombre y su tipo MIME reales. No se guarda ninguna copia local.
- Diferencias con la web (`src/pages/documents/DocumentsPage.vue`): pantalla en lugar de diálogo; botón flotante en lugar del botón del encabezado; ante `NEX-DOC-001` se muestra el motivo del backend en lugar del genérico "Los datos enviados no son válidos.".

## Búsqueda por nombre (#22)

- Como en la web, un campo "Buscar por nombre" arriba de la lista busca mientras se escribe: Orbit consulta a NexusBack con `q` 300 ms después de la última tecla, y cada tecla reemplaza la búsqueda pendiente. El texto se envía sin espacios al principio ni al final; vacío, se lista todo.
- NexusBack busca en el nombre y en el nombre original del archivo, sin distinguir mayúsculas.
- La X del campo borra la búsqueda y vuelve a listar todo. El botón de búsqueda del teclado lo cierra. Cambiar de empresa borra la búsqueda.
- Sin coincidencias: "No se encontraron documentos para la búsqueda.". Al volver de una subida se recarga la lista con la búsqueda que haya.
- Diferencia con la web: no hay filtro por categoría, porque la web tampoco lo tiene.

## Decisión de Orbit: comportamientos y estados

- La pantalla observa la empresa activa. Al cambiar de empresa el listado se vuelve a pedir, pasando antes por el estado de carga, de modo que nunca se muestran archivos de la empresa anterior.
- Estados del listado: carga, contenido, vacío y error. El error ofrece reintentar. El cambio entre estados usa un fundido breve.
- Cada archivo se muestra en una tarjeta con su ícono, nombre, tamaño y fecha, y un ícono de descarga que indica la acción al tocarla. El título está en la barra superior ([`navigation.md`](navigation.md)).
- `NEX-DOC-002` en el listado se presenta como falta de acceso a los archivos de la empresa, porque el mensaje literal del backend ("Documento no encontrado") no describe la situación en un listado. El código recibido se usa para elegir el mensaje, no se reemplaza por un error genérico.
- Un fallo de conexión se informa por separado de un error devuelto por NexusBack.
- La URL firmada se pide recién al tocar el archivo, se entrega al sistema y se descarta. No se guarda ni se reutiliza, porque expira al minuto.
- La descarga se delega a `DownloadManager`, el servicio del sistema. Orbit no implementa la transferencia ni accede al almacenamiento de NexusBack por fuera de la URL firmada.
- El archivo se guarda con su nombre original en la carpeta Descargas del dispositivo.
- La pantalla solo es accesible desde la navegación protegida, con una sesión válida y una empresa activa.

## Dependencias

Contrato consumido: [`docs/nexusback/cloud.md`](../docs/nexusback/cloud.md).
Empresa activa: `data/session/ActiveCompany.kt`, establecida en la selección de empresa ([`company.md`](company.md)).

## Criterios de aceptación

- El usuario puede consultar los archivos de su empresa activa.
- El listado respeta las autorizaciones de NexusBack; no se muestran archivos de empresas no autorizadas.
- Es posible descargar un archivo mediante el flujo autorizado, y el usuario recibe información del resultado.
- Se pueden elegir documentos del dispositivo con el selector nativo y cargarlos a la empresa activa mediante NexusBack, respetando los tipos y el tamaño máximo del backend.
- Se muestra el estado durante la carga y su resultado; los documentos cargados aparecen en el listado.
- Los errores de carga se presentan de forma clara.
- Se puede buscar por nombre, limpiar la búsqueda y, sin coincidencias, se muestra el estado vacío (#22).
- Se manejan los errores de conectividad, las respuestas de error del backend y los listados vacíos.
- Al cambiar de empresa se actualiza el contenido.

## Verificaciones realizadas

- Emulador: listado de una empresa con archivos, empresa sin archivos, descarga de un PDF y apertura del archivo descargado para comprobar su integridad, cambio de empresa, error de conexión en el listado con reintento exitoso, y error al preparar la descarga con el backend detenido.
- Tests unitarios: `CloudViewModelTest` (listado con contenido, listado vacío, acceso no autorizado, cambio de empresa, descarga exitosa y fallo de red al descargar).
- Carga (#21), en el emulador contra NexusBack local, en "Segunda empresa": mensaje sin archivo elegido, rechazo de un PDF de 7 MB al elegirlo, subida de un PDF de 745 B con nombre, aviso "Documento cargado correctamente." al volver, aparición en el listado con tamaño y fecha, y descarga y apertura del archivo subido.
- Búsqueda (#22), en el emulador en "Segunda empresa": búsqueda mientras se escribe, búsqueda sin coincidencias, X para limpiar y búsqueda borrada al cambiar de empresa. Reportes se probó sin cambios después de pasar sus campos a `ui/common`.
- Tests unitarios de la búsqueda (#22), en `CloudViewModelTest`: envío al dejar de escribir, vacío de búsqueda, limpiar la búsqueda y cambio de empresa.
- Tests unitarios de la carga: `CloudUploadViewModelTest` (datos enviados, nombre vacío, sin archivo, archivo de más de 6 MiB, nombre de más de 255 caracteres, `NEX-DOC-001` con motivo, 403 y fallo de conexión con reintento).

## Excluidos

- Edición y borrado de archivos.
- Captura directa con la cámara, prevista como ampliación opcional del #21.
- Barra de progreso con porcentaje de la carga: se muestra un indicador sin porcentaje, como el "Subiendo..." de la web.
- Categorías: la web tampoco las muestra.
- Visores de contenido y lectura de hojas de archivos XLSX.
- Copia local del Cloud y almacenamiento propio.

## Permisos de Android

`WRITE_EXTERNAL_STORAGE` declarado con `maxSdkVersion="28"`: `DownloadManager` lo exige para escribir en la carpeta Descargas en Android 8 y 9. Desde Android 10 no se requiere ningún permiso, y Orbit no lo solicita. La carga no necesita permisos: el selector de documentos le da a Orbit acceso solo al archivo elegido.