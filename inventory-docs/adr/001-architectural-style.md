# ADR 001: Architectural Style Selection

**Status**: Accepted
**Date**: 2024-01-15
**Deciders**: Project Team

## Context
We need to select an architectural style for the Inventory Management System that satisfies:
- Separation of presentation, business logic, and data access
- Support for desktop client (JavaFX) and REST API
- Maintainability and testability
- Team familiarity with the approach

## Decision
We will use **Layered Architecture** combined with **Client-Server Architecture**.

### Layers:
1. **Presentation Layer** - JavaFX Desktop Client
2. **API Layer** - Spring Boot REST Controllers
3. **Service Layer** - Business Logic Services
4. **Repository Layer** - Data Access (Spring Data JPA)
5. **Domain Layer** - Entities, Value Objects
6. **Database Layer** - PostgreSQL

### Client-Server:
- JavaFX Client ↔ Spring Boot REST API (HTTP/JSON)
- Stateless communication via JWT tokens

## Consequences
### Positive
- Clear separation of concerns
- Each layer can be developed/tested independently
- Familiar to team members
- Easy to understand and maintain
- Supports future migration (e.g., web frontend)

### Negative
- Potential for layer leakage if not disciplined
- More boilerplate than some alternatives
- Performance overhead from layer abstraction

## Alternatives Considered
- **Microservices**: Overkill for academic project, adds operational complexity
- **Hexagonal/Clean Architecture**: Good but more complex, team less familiar
- **Monolithic with Modules**: Similar to layered but less explicit separation