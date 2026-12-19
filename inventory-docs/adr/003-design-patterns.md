# ADR 003: Design Pattern Selection

**Status**: Accepted
**Date**: 2026-12-18
**Deciders**: Project Team

## Implemented patterns and source evidence

### 1. Factory — Creational
**Implementation**: `inventory-backend/.../service/ItemFactory.java`

`ItemFactory.create(...)` centralizes construction of an `Item` from an `ItemDTO`, category, optional structured storage location and username. It creates the entity with its required relationships and initial audit fields before the service persists it.

### 2. Builder — Creational
**Implementation**: Shared DTOs and entities use Lombok `@Builder` / `@SuperBuilder`, including `StorageLocationDTO`, `ItemDTO`, `TransactionDTO` and report DTOs.

The builder makes optional fields explicit and avoids long positional constructors.

### 3. Strategy — Behavioral
**Implementation**: `inventory-backend/.../service/export/ItemExportStrategy.java`, `CsvItemExportStrategy.java`, and `ExcelItemExportStrategy.java`.

`FileServiceImpl` selects an export strategy by format (`csv` or `xlsx`). New formats can be added by implementing the strategy contract without adding format-specific branches to the file service.

### 4. Observer — Behavioral
**Implementation**: `LowStockThresholdCrossedEvent` and `LowStockThresholdCrossedListener`.

Item creation, update and stock adjustment publish an event only when an item crosses into low-stock status. The listener runs after the business transaction commits and records an audit alert. This separates stock operations from alert handling.

### 5. Adapter — Structural
**Implementation**: `JwtAuthenticationFilter`.

The filter adapts an HTTP Bearer JWT into a Spring Security `Authentication` object and places it in the `SecurityContext`, allowing the rest of the application to use Spring Security's standard authentication abstraction.

## SOLID notes

- **Single Responsibility**: item construction, item business rules, file format exports and low-stock alert handling are separated into distinct classes.
- **Open/Closed**: new export formats can be added through `ItemExportStrategy`.
- **Liskov Substitution**: CSV and Excel exporters implement the same strategy contract.
- **Interface Segregation**: export strategies expose only `format()` and `export(...)`.
- **Dependency Inversion**: services depend on repository and strategy abstractions, with Spring providing implementations.

These are concrete source-level examples, not a claim that every class is a perfect application of every SOLID principle.
