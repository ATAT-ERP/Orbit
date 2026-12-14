# Facturación (billing)

Contrato verificado contra el código de NexusBack en `main` (`6757a49`, 29/11/2026): `CompanyScopedBillingView`, `PointOfSaleListCreateView` y `PointOfSaleSerializer` en `apps/billing/views/point_of_sale.py` y `apps/billing/serializers/point_of_sale.py`; `CompanyScopedInvoiceView`, `InvoiceListCreateView` e `InvoiceDetailView` en `apps/billing/views/invoice.py`; `CompanyScopedCreditNoteView`, `CreditNoteListCreateView` y `CreditNoteDetailView` en `apps/billing/views/credit_note.py`; `CreditNoteItemListCreateView` en `apps/billing/views/credit_note_item.py`; los serializers de `apps/billing/serializers/`, los modelos de `apps/billing/models/`, los enums de `apps/billing/enums/` y el enrutado de `apps/billing/urls.py`, incluido bajo `api/billing/` en `config/urls.py`. Probado contra NexusBack local solo el caso de empresas sin perfil fiscal.

## Autenticación y alcance comunes

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid). El backend exige membresía del usuario en esa empresa y que la empresa tenga perfil fiscal.
- Las respuestas no tienen paginación. Los importes llegan como texto decimal con dos decimales (`"1210.00"`) y las fechas como `AAAA-MM-DD`.

## GET /api/billing/companies/{company_id}/invoices/

- **Query (opcional):** `status`, `invoice_type`, `point_of_sale`, `issue_date_from`, `issue_date_to`, `receiver` y `number`. Orbit no los envía: igual que PortalWeb, filtra en el dispositivo la lista completa de facturas y notas de crédito (#22), porque el listado de notas de crédito no acepta filtros.
- **Response 200:** arreglo de facturas, ordenado por `created_at` e `id` descendentes. Cada factura:
  ```json
  {
    "id": 1,
    "point_of_sale": 1,
    "point_of_sale_number": "00001",
    "invoice_type": 1,
    "invoice_type_display": "Factura A",
    "status": "draft | issued | cancelled",
    "number": "int | null",
    "formatted_number": "00001-00000001 | null",
    "issue_date": "AAAA-MM-DD | null",
    "concept": 1,
    "concept_display": "Productos",
    "service_date_from": "AAAA-MM-DD | null",
    "service_date_to": "AAAA-MM-DD | null",
    "due_date": "AAAA-MM-DD | null",
    "currency": "ARS",
    "receiver_name": "string",
    "receiver_vat_condition": 1,
    "receiver_document_type": 80,
    "receiver_document_number": "string",
    "receiver_address": "string",
    "items": [
      { "id": 1, "invoice": 1, "description": "string", "quantity": "1.00", "unit_price": "1000.00", "discount": "0.00", "tax_treatment": "taxed", "vat_rate": "int | null" }
    ],
    "taxes": [
      { "id": 1, "tax_type": "vat", "vat_rate": "int | null", "base_amount": "1000.00", "amount": "210.00" }
    ],
    "net_taxed": "1000.00",
    "net_untaxed": "0.00",
    "net_exempt": "0.00",
    "vat_amount": "210.00",
    "total": "1210.00",
    "issuer_legal_name": "string | null",
    "issuer_tax_id": "string | null",
    "issuer_address": "string | null",
    "issuer_vat_condition": "int | null",
    "issuer_gross_income": "string | null",
    "issuer_activity_start_date": "AAAA-MM-DD | null",
    "created_at": "2026-11-29T11:50:28Z",
    "updated_at": "2026-11-29T11:50:28Z"
  }
  ```
- Además llegan `exchange_rate`, `exchange_rate_date` y `exchange_rate_source`, que Orbit no usa. Número, fecha de emisión y datos del emisor se completan al emitir: en un borrador son `null`.

## GET /api/billing/companies/{company_id}/invoices/{id}/

- `id`: entero. **Response 200:** una factura con la misma forma que en el listado.

## GET /api/billing/companies/{company_id}/credit-notes/

- **Response 200:** arreglo de notas de crédito, ordenado por `created_at` e `id` descendentes. Cada nota:
  ```json
  {
    "id": 1,
    "point_of_sale": 1,
    "credit_note_type": 3,
    "status": "draft | issued",
    "number": "int | null",
    "issue_date": "AAAA-MM-DD | null",
    "currency": "ARS",
    "credit_note_invoices": [
      { "id": 1, "credit_note": 1, "invoice": 1, "total": "1210.00" }
    ],
    "receiver_name": "string | null",
    "receiver_vat_condition": "int | null",
    "receiver_document_type": "int | null",
    "receiver_document_number": "string | null",
    "receiver_address": "string | null",
    "net_taxed": "1000.00",
    "net_untaxed": "0.00",
    "net_exempt": "0.00",
    "vat_amount": "210.00",
    "total": "1210.00",
    "issuer_legal_name": "string | null",
    "issuer_tax_id": "string | null",
    "issuer_address": "string | null",
    "issuer_vat_condition": "int | null",
    "issuer_gross_income": "string | null",
    "issuer_activity_start_date": "AAAA-MM-DD | null",
    "created_at": "2026-11-29T11:50:28Z",
    "updated_at": "2026-11-29T11:50:28Z"
  }
  ```
- `credit_note_type` llega solo como código (3, 8 o 13), sin texto, y `point_of_sale` como identificador, sin número formateado. También llegan los campos de cotización, que Orbit no usa.

## GET /api/billing/companies/{company_id}/credit-notes/{id}/

- `id`: entero. **Response 200:** una nota de crédito con la misma forma que en el listado.

## GET /api/billing/companies/{company_id}/credit-notes/{id}/items/

- **Response 200:** arreglo de ítems de la nota, ordenado por `id`:
  ```json
  [
    { "id": 1, "credit_note_invoice": 1, "description": "string", "quantity": "1.00", "unit_price": "1000.00", "discount": "0.00", "tax_treatment": "taxed", "vat_rate": "int | null" }
  ]
  ```

## GET /api/billing/companies/{company_id}/points-of-sale/

- **Response 200:** arreglo de puntos de venta:
  ```json
  [
    { "id": 1, "fiscal_profile": 1, "number": "00001", "is_active": true, "created_at": "...", "updated_at": "..." }
  ]
  ```
- `number` es el número formateado del punto de venta.

## Códigos usados como valores

- `invoice_type`: 1 Factura A, 6 Factura B, 11 Factura C. `credit_note_type`: 3, 8 y 13 (Nota de crédito A, B y C).
- `receiver_document_type`: 80 CUIT, 86 CUIL, 87 CDI, 96 DNI.
- Condición de IVA: 1, 4, 5, 6, 13, 15 y 16. Alícuota de IVA: 3, 9, 8, 4, 5 y 6. Son los códigos de ARCA definidos en los enums de NexusBack.
- `tax_treatment`: `taxed`, `exempt`, `untaxed`, `not_discriminated`. `tax_type`: `vat`.

## Errores

- `404`: la empresa no tiene perfil fiscal (en cualquiera de estos endpoints), la empresa no existe o el comprobante no existe. Respuesta estándar de DRF, sin código `NEX-*`. Sin perfil fiscal:
  ```json
  { "detail": "No FiscalProfile matches the given query." }
  ```
- `403`: el usuario no es miembro de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `400`: filtros de la query inválidos. Orbit no envía filtros.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `dto/BillingService.kt`: `getInvoices`, `getInvoice`, `getCreditNotes`, `getCreditNote`, `getCreditNoteItems` y `getPointsOfSale`.
- `dto/BillingRepository.kt`: expone cada operación como `NetworkResult` mediante `SafeApiCall`.
- `dto/InvoiceDto.kt` (`InvoiceDto`, `InvoiceItemDto`, `InvoiceTaxDto`), `dto/CreditNoteDto.kt` (`CreditNoteDto`, `CreditNoteInvoiceDto`, `CreditNoteItemDto`) y `dto/PointOfSaleDto.kt`: solo los campos que muestran el dashboard y la consulta de comprobantes, más los que usan los filtros: en la factura `point_of_sale`, `invoice_type` y `number` (#22).

## Pendiente de verificar

- Las respuestas 200 con comprobantes no se probaron contra NexusBack local: las empresas de prueba no tienen perfil fiscal. Además, la base local tiene pendientes dos migraciones de billing, que pueden afectar estos listados cuando haya datos.

## No consumido por Orbit

La creación, edición y emisión de facturas y notas de crédito, la gestión de ítems, la representación PDF, el perfil fiscal, la gestión de puntos de venta y las cotizaciones existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.