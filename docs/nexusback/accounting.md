# Contabilidad (accounting)

Contrato verificado contra el código de NexusBack en `main` (`6757a49`, 29/11/2026): `JournalEntryListView`, `JournalEntryHistoryMixin` y `CompanyAccessMixin` en `apps/accounting/views.py`, `JournalEntrySerializer` y `JournalEntryListQuerySerializer` en `apps/accounting/serializers/journal_entry.py`, modelo `JournalEntry` en `apps/accounting/models/journal_entry.py`, enums de `apps/accounting/enums/` y el enrutado de `apps/accounting/urls.py`, incluido bajo `api/accounting/` en `config/urls.py`. Listado probado contra NexusBack local.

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

## Errores

- `403`: el usuario no es miembro de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `404`: la empresa no existe. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `400`: filtros de la query inválidos. Orbit no envía filtros.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `dto/AccountingService.kt`: `getJournalEntries(companyId)`.
- `dto/AccountingRepository.kt`: expone la operación como `NetworkResult` mediante `SafeApiCall`.
- `dto/JournalEntryDto.kt`: `id`, `number`, `accounting_date`, `description` y `status`. El resto de los campos llega en la respuesta pero el dashboard no los usa.

## No consumido por Orbit

El detalle de asientos, los borradores, la publicación, la reversión, la importación, el plan de cuentas y los reportes existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.