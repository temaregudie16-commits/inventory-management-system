# Inventory Management System — Feature Additions

This document records the additive feature work in this package. Existing modules and business rules are retained; the new database change is Liquibase changeSet `008-create-storage-locations`.

## 1. Structured storage locations

A hierarchical location directory is now available:

`WAREHOUSE → ROOM → SHELF → RACK → BIN`

- Storage locations have a unique code, name, type, optional parent and description.
- Parent level validation is enforced by the backend.
- Warehouses must be roots; every lower level must have the immediately preceding level as parent.
- Cycles are rejected.
- A location with active children cannot be deactivated.
- A location assigned to active items cannot be deactivated.
- Existing free-text `items.location` values are retained.
- `items.storage_location_id` is nullable, so existing rows remain valid.
- JavaFX has a Storage Locations management screen and item forms can select a structured location.

## 2. Import and export

- `POST /api/items/import/csv` imports CSV rows.
- `POST /api/items/import/xlsx` imports the first worksheet in an Excel workbook.
- Both import endpoints validate required headers, DTO constraints, duplicate item codes and duplicate barcodes. They return imported/failed counts and row-specific error messages.
- `GET /api/items/export/csv` exports all active items as CSV.
- `GET /api/items/export/xlsx` exports all active items as a genuine Office Open XML workbook.
- The JavaFX Items screen includes CSV/Excel import and CSV/Excel export actions.
- Imports are row-by-row: valid rows are saved while invalid rows are reported. This is intentional partial-import behavior, not an all-or-nothing batch.

## 3. Date-filtered reports

The Reports screen now has From Date and To Date controls. The selected range is sent to the existing transaction report endpoint. The inventory summary remains an all-current-inventory snapshot because it is not a historical inventory valuation report.

## 4. API security

- Location reads allow authenticated ADMIN, MANAGER, STAFF and VIEWER roles.
- Location create/update allow ADMIN and MANAGER.
- Location deactivation is ADMIN-only.
- Item import is ADMIN/MANAGER-only.
- Item export allows authenticated inventory roles.

## 5. Low-stock observer event

Item creation, item updates, direct stock adjustments and transaction-driven stock changes publish a `LowStockThresholdCrossedEvent` only when an item moves from above the reorder threshold to at-or-below the threshold. A transactional event listener runs after the stock transaction commits and records a `LOW_STOCK_ALERT` audit entry. This avoids recording duplicate alerts for every later edit of an item that was already low.

## 6. Design patterns and SOLID evidence

The implementation now has concrete source evidence for:
- Factory: `ItemFactory`.
- Builder: Lombok builders on DTOs and entities.
- Strategy: `ItemExportStrategy` with CSV and XLSX implementations.
- Observer: `LowStockThresholdCrossedEvent` and its listener.
- Adapter: `JwtAuthenticationFilter`, which adapts bearer JWT requests to Spring Security authentication.

See `inventory-docs/adr/003-design-patterns.md` and `inventory-docs/uml/storage-location-and-alerts.puml`.

## 7. Database safety

The migration is additive. It creates `storage_locations`, adds a nullable foreign key column to `items`, and adds an index. It does not drop tables, rewrite existing item location strings, reset user accounts, or delete existing records.

## 8. Existing behavior retained

Existing authentication, roles, item/category/transaction workflows, stock approval/rejection rules, audit logging, dashboard, low-stock screens, user management, and redesigned JavaFX styling are retained. No existing transaction approval behavior was intentionally changed.

## 9. Validation status

Source-level checks and archive structure checks were performed. A full Maven build and database migration execution must still be run in the target Windows environment before production use. The archive is not represented as runtime-tested against the user's local PostgreSQL database.
