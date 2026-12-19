# Archivos (cloud)

Contrato verificado contra el código de NexusBack en `main` (29/10/2026): `FileViewSet` en `apps/cloud/files/api/views.py`, `FileSerializer` y `ListQuerySerializer` en `apps/cloud/files/api/serializers.py`, `check_company_access` en `apps/cloud/files/services.py`, modelo `File` en `apps/cloud/models.py` y el enrutado de `apps/cloud/urls.py` con `apps/cloud/files/api/urls.py`. Listado y descarga probados desde Orbit contra NexusBack local.

Alta (`POST`) verificada contra `main` 6757a49 (29/11/2026): `FileViewSet.create`, `FileCreateSerializer` y `create_file` en `apps/cloud/files/services.py`, con los límites de `config/settings.py`. Probada desde Orbit contra NexusBack local el 13/12/2026.

## GET /api/cloud/files/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Query:** `company_id` (uuid, requerido). El backend exige membresía del usuario en esa empresa. Admite además `q` (texto; busca sin distinguir mayúsculas en `name` y `original_name`) y `category_id`. Orbit envía `q` desde el campo de búsqueda (#22), sin espacios al principio ni al final y solo si no queda vacío; `category_id` no lo utiliza.
- **Response 200:** arreglo JSON sin paginación, ordenado por `created_at` descendente.
  ```json
  [
    {
      "id": "uuid",
      "company_id": "uuid",
      "name": "string",
      "original_name": "string",
      "mime_type": "string",
      "size": 0,
      "category_id": "uuid | null",
      "created_at": "2026-10-29T04:51:33.645669Z",
      "updated_at": "2026-10-29T04:51:33.645669Z"
    }
  ]
  ```
- `storage_key` no se expone. Las fechas llegan en ISO 8601 con zona UTC.

## GET /api/cloud/files/{id}/download/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Parámetros:** ninguno. A diferencia del listado, no recibe `company_id`: autoriza por la membresía del usuario en la empresa dueña del archivo.
- **Response 200:**
  ```json
  { "url": "https://<proyecto>.supabase.co/storage/v1/object/sign/documents/<company_id>/<file_id>?token=...&download=<original_name>" }
  ```
- La URL es absoluta y **expira a los 60 segundos** (`SIGNED_URL_EXPIRATION_SECONDS`). Incluye el nombre original como nombre de descarga. Una empresa inactiva conserva la descarga de su histórico.

## POST /api/cloud/files/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Body:** `multipart/form-data`.
  - `company_id` (uuid, requerido): empresa donde se guarda el documento. Exige membresía y que la empresa esté activa.
  - `file` (archivo, requerido): el nombre y el tipo MIME de la parte se guardan como `original_name` y `mime_type`.
  - `name` (texto, opcional, máximo 255): si no se envía, se usa el nombre del archivo.
  - `category_id` (uuid, opcional): Orbit no lo envía.
- **Restricciones:** tipos `application/pdf`, `image/jpeg`, `image/png`, DOCX (`application/vnd.openxmlformats-officedocument.wordprocessingml.document`) y XLSX (`application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`), según el tipo declarado en la parte. Tamaño máximo por archivo `DOCUMENT_MAX_SIZE_MB` (6 MiB por defecto; el `.env` no lo cambia). Archivos vacíos no se aceptan. El alta no controla el cupo por empresa (`DOCUMENT_COMPANY_LIMIT_MB`, 12 MiB), que solo informa `GET .../usage/`.
- **Response 201:** la metadata del documento creado, con la misma forma que un elemento del listado.
- Primero se sube el archivo al bucket `documents` de Supabase Storage con la clave `<company_id>/<file_id>` y después se guarda la metadata; si falla la base de datos, el archivo subido se borra.

## Errores

- `400` con `NEX-DOC-001`: datos de la solicitud inválidos, por ejemplo `company_id` ausente o mal formado. En el alta, `errors.file` trae el motivo: "El archivo no puede estar vacío.", "El archivo supera el tamaño máximo permitido." o "El tipo de archivo no está permitido." Los mensajes propios de DRF (por ejemplo, un `name` de más de 255 caracteres) llegan en inglés, porque `LANGUAGE_CODE` es `en-us`.
  ```json
  { "code": "NEX-DOC-001", "message": "Los datos enviados no son válidos.", "errors": { "campo": ["..."] } }
  ```
- `404` con `NEX-DOC-002`: archivo inexistente, o usuario sin membresía en la empresa. El backend responde lo mismo en ambos casos, de forma deliberada, para no revelar la existencia del archivo. También es la respuesta del listado cuando se pide una empresa ajena.
  ```json
  { "code": "NEX-DOC-002", "message": "Documento no encontrado." }
  ```
- `502` con `NEX-DOC-003`: el alta no pudo guardar el archivo en el almacenamiento.
  ```json
  { "code": "NEX-DOC-003", "message": "No fue posible almacenar el documento." }
  ```
- `502` con `NEX-DOC-004`: no se pudo generar la URL firmada en el almacenamiento.
- `403` estándar de DRF, sin `NEX-*`: alta en una empresa inactiva.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `data/network/CloudService.kt`: `getFiles(companyId, query)` (`query` nulo no se envía), `getDownloadUrl(fileId)` y `uploadFile(companyId, file, name)` (multipart; `name` nulo no se envía).
- `data/repository/CloudRepository.kt`: expone las tres operaciones como `NetworkResult` mediante `SafeApiCall`. `uploadFile` arma las partes con el nombre y el tipo MIME del archivo elegido.
- `NetworkResult.Error.errors` conserva los motivos por campo de `NEX-DOC-001`.
- `data/network/NexusBackClient.kt`: el tiempo de envío es de 60 segundos para que una subida de varios MB no se corte con conexiones lentas.
- `data/model/CloudFileDto.kt`: `id`, `name`, `original_name`, `mime_type`, `size` y `created_at`. `company_id`, `category_id` y `updated_at` llegan en la respuesta pero la pantalla no los usa. En el mismo archivo, `DownloadUrlDto` (`url`).

## No consumido por Orbit

`PATCH` (renombrado), `GET .../usage/` y los endpoints de hojas de XLSX existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.