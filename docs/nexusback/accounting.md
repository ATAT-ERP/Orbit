# Contabilidad (accounting)

Contrato verificado contra el código de NexusBack en `main` (`6757a49`, 29/11/2026): `JournalEntryListView`, `JournalEntryDetailView`, `JournalEntryHistoryMixin` y `CompanyAccessMixin` en `apps/accounting/views.py`, `JournalEntrySerializer`, `JournalEntryDetailSerializer`, `JournalLineSerializer` y `JournalEntryListQuerySerializer` en `apps/accounting/serializers/journal_entry.py`, modelos `JournalEntry` y `JournalLine` en `apps/accounting/models/`, enums de `apps/accounting/enums/` y el enrutado de `apps/accounting/urls.py`, incluido bajo `api/accounting/` en `config/urls.py`. Listado probado contra NexusBack local; el detalle no pudo probarse porque las empresas de prueba no tienen asientos.

## GET /api/accounting/companies/{company_id}/journal-entries/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid). El backend exige membresía del usuario en esa empresa.
- **Query (opcional):** `accounting_date_from`, `accounting_date_to`, `status` y `source_type`. Orbit no los utiliza.
- **Response 200:** arreglo JSON sin paginación con el historial contable: excluye los borradores (`DRAFT`). Ordenado por `accounting_date` y `number` ascendentes.
  ```json
  [
    {
      "id": 1,
      "number": 1,
      "accounting_date": "2026-11-29",
      "description": "string",
      "status": "POSTED",
      "source_type": "MANUAL",
      "source_id": "string | null",
      "currency": "ARS",
      "created_by": "uuid | null",
      "reversal_of": "int | null",
      "metadata": {},
      "created_at": "2026-11-29T11:50:28Z",
      "updated_at": "2026-11-29T11:50:28Z"
    }
  ]
  ```
- `status` en el historial: `POSTED` o `REVERSED`. `source_type`: `MANUAL`, `INVOICE`, `PAYMENT` o `IMPORT`. `accounting_date` llega como fecha `AAAA-MM-DD`.

## GET /api/accounting/companies/{company_id}/journal-entries/{id}/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid) e `id` (entero) del asiento. Solo busca dentro del historial de la empresa: un borrador o un asiento de otra empresa responde `404`.
- **Response 200:** los mismos campos del listado más `lines`, los movimientos en orden de registro.
  ```json
  {
    "id": 1,
    "number": 1,
    "accounting_date": "2026-11-29",
    "description": "string",
    "status": "POSTED",
    "source_type": "MANUAL",
    "source_id": "string | null",
    "currency": "ARS",
    "created_by": "uuid | null",
    "reversal_of": "int | null",
    "metadata": {},
    "created_at": "2026-11-29T11:50:28Z",
    "updated_at": "2026-11-29T11:50:28Z",
    "lines": [
      {
        "id": 1,
        "account": 10,
        "account_code": "string",
        "account_name": "string",
        "description": "string",
        "debit": "1210.00",
        "credit": "0.00"
      }
    ]
  }
  ```
- Importes `debit` y `credit` como texto decimal con dos decimales. En cada movimiento uno de los dos es mayor que cero y el otro es cero (restricción del modelo `JournalLine`).

## Errores

- `403`: el usuario no es miembro de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `404`: la empresa no existe o, en el detalle, el asiento no está en su historial. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `400`: filtros de la query inválidos. Orbit no envía filtros.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `dto/AccountingService.kt`: `getJournalEntries(companyId)` y `getJournalEntry(companyId, entryId)`.
- `dto/AccountingRepository.kt`: expone ambas operaciones como `NetworkResult` mediante `SafeApiCall`.
- `dto/JournalEntryDto.kt`: `JournalEntryDto` (listado: `id`, `number`, `accounting_date`, `description` y `status`), `JournalEntryDetailDto` (además `source_type`, `source_id`, `currency`, `created_at` y `lines`) y `JournalLineDto` (`id`, `account_code`, `account_name`, `description`, `debit` y `credit`). El resto de los campos llega en la respuesta pero Orbit no los usa.
- Consumidores: el dashboard ([`specs/dashboard.md`](../../specs/dashboard.md)) y la consulta de asientos ([`specs/accounting.md`](../../specs/accounting.md)).

## No consumido por Orbit

Los borradores, la publicación, la reversión, la importación, el plan de cuentas y los reportes existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.