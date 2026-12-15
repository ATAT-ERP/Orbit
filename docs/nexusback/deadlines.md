# Vencimientos (deadlines)

Contrato verificado contra el código de NexusBack en `main` (`a9ab0f0`, 14/12/2026, mismo código que `d52ac75`): `DeadlineListView` y `DeadlineDetailView` en `apps/deadlines/api/views.py`, `DeadlineSerializer` y `DeadlineFilterSerializer` en `apps/deadlines/api/serializers.py`, modelo `Deadline` en `apps/deadlines/models.py`, el enrutado de `apps/deadlines/api/urls.py` (incluido bajo `api/` en `config/urls.py`) y `docs/DEADLINES.md`.

Los vencimientos son tareas privadas: cada usuario ve solo las propias (`owner`) de compañías donde conserva membresía, aunque otros usuarios compartan la compañía. En NexusBack el "cliente" de un vencimiento es la compañía.

## GET /api/deadlines/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Query (opcional):** `company_id` (uuid), `status` (`pending` o `completed`), `due_date_from` y `due_date_to` (`AAAA-MM-DD`). Un valor inválido o un rango con la fecha final anterior a la inicial responde `400`.
- **Response 200:** arreglo JSON sin paginación, ordenado por `due_date` e `id` ascendentes.
  ```json
  [
    {
      "id": "uuid",
      "owner": "uuid",
      "company": "uuid",
      "name": "string",
      "period": "string | null",
      "due_date": "AAAA-MM-DD",
      "status": "pending | completed",
      "notes": "string | null",
      "created_at": "AAAA-MM-DDTHH:MM:SS.ffffffZ",
      "updated_at": "AAAA-MM-DDTHH:MM:SS.ffffffZ",
      "overdue": false,
      "due_soon": false
    }
  ]
  ```
- `overdue` y `due_soon` no se guardan: NexusBack los calcula con la fecha de Argentina. `overdue` es una tarea pendiente con fecha anterior a hoy; `due_soon`, una pendiente que vence entre hoy y los próximos siete días. Una tarea completada tiene los dos en `false`.

## GET /api/deadlines/{id}/

- **Ruta:** `id` (uuid).
- **Response 200:** un vencimiento con la misma forma que el listado.

## Errores

- `400`: filtros inválidos o rango invertido. Respuesta estándar de DRF por campo, sin código `NEX-*`; el rango invertido responde `{"due_date_to": ["La fecha final debe ser igual o posterior a la inicial."]}`.
- `404`: en el detalle, el vencimiento no existe, es de otro usuario o el usuario ya no es miembro de su compañía. Respuesta estándar de DRF.
- `401`: sin Bearer o con Bearer inválido (`NEX-USR-010`).

## Uso en Orbit

- `dto/DeadlineService.kt`: `getDeadlines(companyId, dateFrom, dateTo)` y `getDeadline(deadlineId)`. Orbit siempre envía `company_id` con la empresa activa; las fechas, solo si están cargadas. No envía `status`: el filtro de estado de Orbit separa los cuatro estados que se muestran sobre la lista completa devuelta.
- `dto/DeadlineRepository.kt`: expone las dos operaciones como `NetworkResult` mediante `SafeApiCall`.
- `dto/DeadlineDto.kt`: todos los campos de la respuesta salvo `owner`.

## No consumido por Orbit

La creación (`POST`), la edición (`PUT` y `PATCH`, incluido completar o reabrir) y la eliminación (`DELETE`) existen en el backend pero no se usan desde el móvil en esta etapa (#33). Completar vencimientos está previsto en el #34.