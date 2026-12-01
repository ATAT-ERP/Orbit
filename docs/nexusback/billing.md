# Facturación (billing)

Contrato verificado contra el código de NexusBack en `main` (`6757a49`, 29/11/2026): `InvoiceListCreateView` y `CompanyScopedInvoiceView` en `apps/billing/views/invoice.py`, `CompanyScopedBillingView` en `apps/billing/views/point_of_sale.py`, `InvoiceSerializer` en `apps/billing/serializers/invoice.py`, `InvoiceFilterSerializer` en `apps/billing/serializers/invoice_filter.py` y el enrutado de `apps/billing/urls.py`, incluido bajo `api/billing/` en `config/urls.py`. Probado contra NexusBack local solo el caso de empresas sin perfil fiscal.

## GET /api/billing/companies/{company_id}/invoices/

- **Auth:** `Authorization: Bearer <access_token>` (requerido).
- **Ruta:** `company_id` (uuid). El backend exige membresía del usuario en esa empresa y que la empresa tenga perfil fiscal.
- **Query (opcional):** `status`, `invoice_type`, `point_of_sale`, `issue_date_from`, `issue_date_to`, `receiver` y `number`. Orbit no los utiliza.
- **Response 200:** arreglo JSON sin paginación con las facturas de la empresa, ordenado por `created_at` e `id` descendentes. Cada elemento incluye, entre otros, `id` (entero), `invoice_type`, `status`, `number`, `formatted_number`, `issue_date`, `currency`, `receiver_name`, `total`, `items`, `taxes`, `created_at` y `updated_at`.

## Errores

- `404`: la empresa no tiene perfil fiscal, o la empresa no existe. Respuesta estándar de DRF, sin código `NEX-*`. Sin perfil fiscal:
  ```json
  { "detail": "No FiscalProfile matches the given query." }
  ```
- `403`: el usuario no es miembro de la empresa. Respuesta estándar de DRF (`detail`), sin código `NEX-*`.
- `400`: filtros de la query inválidos. Orbit no envía filtros.
- `401`: sin Bearer o con Bearer inválido.

## Uso en Orbit

- `dto/BillingService.kt`: `getInvoices(companyId)`.
- `dto/BillingRepository.kt`: expone la operación como `NetworkResult` mediante `SafeApiCall`.
- `dto/InvoiceDto.kt`: solo `id`. El dashboard usa la cantidad de facturas; el resto de los campos llega en la respuesta pero no se usa.

## Pendiente de verificar

- La respuesta 200 con facturas no se probó contra NexusBack local: las empresas de prueba no tienen perfil fiscal. Además, la base local tiene pendientes dos migraciones de billing, que pueden afectar este listado cuando haya datos.

## No consumido por Orbit

El detalle, la creación, la emisión y la representación de facturas, las notas de crédito, los puntos de venta, el perfil fiscal y las cotizaciones existen en el backend pero no se usan desde el móvil. No se documentan acá hasta que se integren.