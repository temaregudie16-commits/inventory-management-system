# ADR 002: Technology Stack Selection

**Status**: Accepted
**Date**: 2024-01-15
**Deciders**: Project Team

## Context
Need to select technologies that meet all course requirements while being practical for a semester project.

## Decisions

### Backend: Spring Boot 3.3.x
- **Why**: Industry standard, excellent ecosystem, meets Servlet/JPA requirements
- **Alternatives**: Jakarta EE (more verbose), Micronaut/Quarkus (less familiar)

### Frontend: JavaFX 21
- **Why**: Course requirement, native desktop, FXML/CSS separation
- **Alternatives**: Swing (legacy), Electron (not Java), Web (not desktop)

### Database: PostgreSQL 16
- **Why**: ACID compliance, JSON support, performance, free, course requirement
- **Alternatives**: MySQL (similar), H2 (embedded only), Oracle (licensing)

### Build: Maven
- **Why**: Course standard, multi-module support, dependency management
- **Alternatives**: Gradle (more flexible but less standard in curriculum)

### Security: JWT + Spring Security
- **Why**: Stateless, scalable, industry standard
- **Alternatives**: Session-based (stateful), OAuth2 (overkill)

### Mapping: MapStruct
- **Why**: Compile-time generation, performance, type-safe
- **Alternatives**: ModelMapper (runtime, slower), Manual (verbose)

### Testing: JUnit 5 + Mockito + TestContainers
- **Why**: Modern, powerful, TestContainers for real DB integration tests
- **Alternatives**: TestNG (older), Embedded DB (less realistic)

## Consequences
All choices align with course requirements and industry practices. Team has varying experience levels, so we'll pair experienced members with learners.