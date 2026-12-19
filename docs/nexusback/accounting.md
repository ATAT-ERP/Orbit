# Contabilidad (accounting)

Contrato verificado contra el código de NexusBack en `main` (`6757a49`, 29/11/2026): `JournalEntryListView`, `JournalEntryDetailView`, `AccountListCreateView`, `DailyJournalView`, `GeneralLedgerView`, `TrialBalanceView`, `JournalEntryHistoryMixin` y `CompanyAccessMixin` en `apps/accounting/views.py`, `JournalEntrySerializer`, `JournalEntryDetailSerializer`, `JournalLineSerializer`, `JournalEntryListQuerySerializer`, `DateRangeQuerySerializer`, `GeneralLedgerRowSerializer` y `TrialBalanceRowSerializer` en `apps/accounting/serializers/journal_entry.py`, `AccountSerializer` en `apps/accounting/serializers/account.py`, modelos `JournalEntry` y `JournalLine` en `apps/accounting/models/`, enums de `apps/accounting/enums/` y el enrutado de `apps/accounting/urls.py`, incluido bajo `api/accounting/` en `config/urls.py`. Listado de asientos, plan de cuentas y reportes probados contra NexusBack local solo con respuestas vacías: las empresas de prueba no tienen cuentas ni asientos, por lo que el detalle y los reportes con datos quedan pendientes de prueba.

## GET /api/accounting/companies/{company_id}/journal-entries/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid). El backend exige membresía del usuario en esa empresa.
- **Query (opcional):** `accounting_date_from` y `accounting_date_to` (`AAAA-MM-DD`), `status` (`POSTED` o `REVERSED`) y `source_type` (`MANUAL`, `INVOICE`, `PAYMENT` o `IMPORT`). Un valor inválido responde `400`. La lista de asientos de Orbit los envía cuando están cargados (#22); el dashboard no envía ninguno.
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

## GET /api/accounting/companies/{company_id}/accounts/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid). El backend exige membresía del usuario en esa empresa.
- **Query (opcional):** `account_type` e `is_active`. Orbit no los utiliza: recibe todas las cuentas del plan y la búsqueda del plan de cuentas se hace en el celular.
- **Response 200:** arreglo JSON sin paginación, ordenado por `code` como texto.
  ```json
  [
    {
      "id": 10,
      "company": "uuid",
      "code": "1.1.01",
      "name": "string",
      "account_type": "ASSET",
      "is_active": true,
      "created_at": "2026-11-29T11:50:28Z",
      "updated_at": "2026-11-29T11:50:28Z"
    }
  ]
  ```

## Reportes contables

Los tres reportes leen solo el historial contable (excluyen los borradores) y aceptan los mismos filtros opcionales en la query: `accounting_date_from` y `accounting_date_to`, con formato `AAAA-MM-DD`. Una fecha con otro formato responde `400`; el backend no valida que la fecha inicial sea anterior a la final. Los importes llegan como texto decimal con dos decimales.

### GET /api/accounting/companies/{company_id}/reports/daily-journal/

- **Response 200:** arreglo JSON sin paginación con los asientos del rango, en la misma forma que el detalle de asiento (incluye `lines`). Ordenado por `accounting_date` y `number` ascendentes.

### GET /api/accounting/companies/{company_id}/reports/general-ledger/{account_id}/

- **Ruta:** `account_id` (entero). Si la cuenta no pertenece a la empresa responde `404`.
- **Response 200:** arreglo JSON sin paginación con los movimientos de la cuenta, ordenados por fecha contable, número de asiento y orden de registro.
  ```json
  [
    {
      "accounting_date": "2026-11-29",
      "entry_number": 1,
      "description": "string",
      "debit": "1210.00",
      "credit": "0.00",
      "balance": "1210.00"
    }
  ]
  ```
- `balance` es el saldo acumulado (Debe menos Haber) después de cada movimiento. Con `accounting_date_from` parte del saldo previo a esa fecha; sin ella parte de cero.

### GET /api/accounting/companies/{company_id}/reports/trial-balance/

- **Response 200:** arreglo JSON sin paginación con una fila por cuenta con movimientos en el rango, ordenado por `code` como texto.
  ```json
  [
    {
      "account": 10,
      "code": "1.1.01",
      "name": "string",
      "total_debit": "1210.00",
      "total_credit": "0.00",
      "balance": "1210.00"
    }
  ]
  ```
- `balance` es `total_debit` menos `total_credit`.

## Errores

- `403`: el usuario no es miembro de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `404`: la empresa no existe; en el detalle, el asiento no está en su historial; en el Libro Mayor, la cuenta no es de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `400`: filtros de la query inválidos. Orbit envía las fechas de los reportes y los filtros de la lista de asientos.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `data/network/AccountingService.kt`: `getJournalEntries(companyId, status, sourceType, dateFrom, dateTo)`, `getJournalEntry(companyId, entryId)`, `getAccounts(companyId)`, `getDailyJournal(companyId, dateFrom, dateTo)`, `getGeneralLedger(companyId, accountId, dateFrom, dateTo)` y `getTrialBalance(companyId, dateFrom, dateTo)`. Los filtros y las fechas son opcionales: si son `null` no se envían.
- `data/repository/AccountingRepository.kt`: expone todas las operaciones como `NetworkResult` mediante `SafeApiCall`.
- `data/model/JournalEntryDto.kt`: `JournalEntryDto` (listado: `id`, `number`, `accounting_date`, `description` y `status`), `JournalEntryDetailDto` (además `source_type`, `source_id`, `currency`, `created_at` y `lines`) y `JournalLineDto` (`id`, `account_code`, `account_name`, `description`, `debit` y `credit`). El resto de los campos llega en la respuesta pero Orbit no los usa.
- `data/model/AccountDto.kt`: `AccountDto` (`id`, `code`, `name`, `account_type` e `is_active`). La respuesta no tiene cuenta padre: el plan de cuentas agrupa por `account_type` y arma los niveles con el código, como PortalWeb. `company`, `created_at` y `updated_at` llegan pero Orbit no los usa.
- `data/model/AccountingReportDto.kt`: `GeneralLedgerRowDto` y `TrialBalanceRowDto`, con todos los campos de cada fila. El Libro Diario reutiliza `JournalEntryDetailDto`.
- Consumidores: el dashboard ([`specs/dashboard.md`](../../specs/dashboard.md)), la consulta de asientos ([`specs/accounting.md`](../../specs/accounting.md)), los reportes contables ([`specs/reports.md`](../../specs/reports.md)) y el plan de cuentas ([`specs/chart-of-accounts.md`](../../specs/chart-of-accounts.md)).

## No consumido por Orbit

Los borradores, la publicación, la reversión, la importación, el alta y la edición de cuentas y la exportación CSV de los reportes (`/export/`) existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.