# Technical Report Template

**Inventory Management System - Integrated Semester Project**

## 1. Title Page
- Project Title: Inventory & Asset Management System
- Course: Advanced Programming and Software Architecture and Design
- Semester: [Semester/Year]
- Group Members: [Names and IDs]
- Instructor: [Instructor Name]
- Submission Date: [Date]

## 2. Abstract / Executive Summary
[250-300 words summarizing the problem, solution, key technologies, and outcomes]

## 3. Introduction and Background
- Problem context
- Motivation
- Scope of the project

## 4. Problem Statement and Justification
- Detailed problem description
- Why this solution is needed
- Target users and stakeholders

## 5. General and Specific Objectives
### 5.1 General Objective
### 5.2 Specific Objectives

## 6. Project Scope and Limitations
- In-scope features
- Out-of-scope features
- Technical limitations
- Assumptions

## 7. Stakeholder Identification and Data-Gathering Methods
- Primary stakeholders
- Data gathering techniques (interviews, surveys, observation)
- Requirements prioritization

## 8. Functional and Non-Functional Requirements
### 8.1 Functional Requirements
| ID | Requirement | Priority |
|----|-------------|----------|
| FR-01 | User authentication and role-based access | High |
| FR-02 | Item/Asset CRUD operations | High |
| FR-03 | Stock transaction management | High |
| FR-04 | Search, filter, sort capabilities | High |
| FR-05 | Low stock alerts | Medium |
| FR-06 | Reporting (inventory, transactions) | High |
| FR-07 | File import/export | Medium |

### 8.2 Non-Functional Requirements
| ID | Requirement | Category | Metric |
|----|-------------|----------|--------|
| NFR-01 | Response time < 2s for 95% requests | Performance | Load test |
| NFR-02 | 99.9% uptime | Availability | Monitoring |
| NFR-03 | Data encryption at rest/transit | Security | Audit |
| NFR-04 | Support 100 concurrent users | Scalability | Load test |
| NFR-05 | WCAG 2.1 AA compliance | Usability | Audit |

## 9. Use Cases and Acceptance Criteria
[Use case diagrams and detailed descriptions with acceptance criteria]

## 10. Quality Attribute Scenarios
| Attribute | Scenario | Tactics | Implementation |
|-----------|----------|---------|----------------|
| Performance | Generate 10000-item report | Async processing, pagination | CompletableFuture, streaming |
| Security | Unauthorized data access | JWT, RBAC, input validation | Spring Security, annotations |
| Reliability | DB connection failure | Retry, circuit breaker | Resilience4j, HikariCP |
| Maintainability | Add new report format | Strategy pattern, interfaces | ReportGenerator interface |
| Testability | Unit test services | Dependency injection, mocks | Constructor injection, Mockito |

## 11. Project Plan and Division of Responsibilities
| Phase | Duration | Tasks | Responsible |
|-------|----------|-------|-------------|
| Planning | Week 1-2 | Requirements, design | All |
| Backend Core | Week 3-5 | API, DB, Auth | Backend team |
| Frontend Core | Week 4-6 | JavaFX UI, integration | Frontend team |
| Demo Modules | Week 5-7 | JDBC, Socket, RMI, Servlet | All |
| Testing | Week 7-8 | Unit, integration, E2E | QA team |
| Documentation | Week 8-9 | Reports, diagrams | All |
| Demo Prep | Week 9-10 | Presentation, rehearsal | All |

## 12. System Architecture and Justification
### 12.1 Architectural Style
- **Primary**: Layered Architecture + Client-Server
- **Justification**: Separation of concerns, testability, maintainability

### 12.2 Architecture Diagram
```
[Include architecture diagram here - see UML folder]
```

### 12.3 Technology Choices Justification
| Component | Choice | Rationale |
|-----------|--------|-----------|
| Desktop UI | JavaFX | Native desktop, FXML, CSS, mature |
| Backend | Spring Boot | Enterprise standard, ecosystem, productivity |
| Database | PostgreSQL | ACID, JSON support, performance, free |
| ORM | Spring Data JPA | Productivity, type safety, query methods |
| Security | JWT + Spring Security | Stateless, scalable, standard |
| Build | Maven | Dependency management, multi-module |

## 13. Relevant UML Diagrams
### 13.1 Use Case Diagram
[See uml/use-case.puml]

### 13.2 Class Diagram
[See uml/class.puml]

### 13.3 Sequence Diagrams
- Login Sequence
- Create Item Sequence
- Stock Transaction Sequence
[See uml/sequences/]

### 13.4 Deployment Diagram
[See uml/deployment.puml]

## 14. Database Design and Entity Relationships
### 14.1 ER Diagram
[See database/er-diagram.puml]

### 14.2 Table Definitions
[See database/schema.sql]

### 14.3 Migration Strategy
- Liquibase for version control
- Rollback procedures documented

## 15. UI Wireframes or JavaFX Interface Design
[Include screenshots or wireframes of key screens]

## 16. Application of SOLID and Other Design Principles
| Principle | Application | Evidence |
|-----------|-------------|----------|
| Single Responsibility | Each service has one reason to change | ItemService, TransactionService, UserService |
| Open/Closed | Report generators extensible via Strategy | ReportGenerator interface |
| Liskov Substitution | DTO inheritance hierarchy | BaseDTO → CategoryDTO, ItemDTO, etc. |
| Interface Segregation | Small, focused interfaces | Service interfaces per domain |
| Dependency Inversion | Services depend on abstractions | Repository interfaces, Service interfaces |

## 17. Design Patterns, Implementations, and Justifications
| Pattern | Category | Location | Problem Solved |
|---------|----------|----------|----------------|
| Factory Method | Creational | DTO/Entity mappers | Object creation logic |
| Builder | Creational | Report DTOs, SearchCriteria | Complex object construction |
| Strategy | Behavioral | ReportService, ExportService | Algorithm variation |
| Observer | Behavioral | Low stock notifications | Decoupled event handling |
| Adapter | Structural | External API integration | Interface compatibility |
| Template Method | Behavioral | BaseService CRUD | Common workflow |

## 18. JavaFX Implementation
- Application structure
- FXML + Controller pattern
- CSS styling
- Event handling
- Background tasks (Task, Service)
- Navigation architecture

## 19. File Handling and Stream Processing
- CSV import/export (Apache Commons CSV)
- Excel export (Apache POI)
- PDF generation (iText/OpenPDF)
- Stream-based processing for large files
- Validation and error handling

## 20. Multithreading and Concurrency Implementation
- Async report generation (@Async)
- Background stock sync
- Thread pools (TaskExecutor, ReportExecutor)
- CompletableFuture for non-blocking operations
- JavaFX Platform.runLater() for UI updates
- Concurrency risk analysis

## 21. JDBC Implementation
- Direct JDBC demo module
- Connection pooling (HikariCP)
- PreparedStatements
- Transaction management
- Batch operations
- ResultSet processing
- Resource cleanup (try-with-resources)

## 22. Networking and Socket Programming Exercise
- TCP Server implementation
- Client implementation
- JSON message protocol
- Concurrent client handling
- Error handling and reconnection

## 23. Java RMI Exercise
- Remote interface definition
- Server implementation (UnicastRemoteObject)
- Registry binding
- Client lookup and invocation
- Serialization considerations

## 24. Servlet Exercise and Spring Boot REST API Implementation
- Servlet lifecycle demo
- Spring Boot REST controllers
- Request/Response handling
- Validation (Bean Validation)
- Exception handling (@ControllerAdvice)
- OpenAPI/Swagger documentation

## 25. Database Integration and Persistence Design
- JPA entity mappings
- Repository pattern
- Query methods vs @Query
- Transaction boundaries
- Auditing (CreatedBy, LastModifiedBy)
- Optimistic locking (@Version)

## 26. Testing Strategy, Test Cases, and Results
### 26.1 Testing Pyramid
- Unit Tests (70%): Service layer, mappers, utilities
- Integration Tests (20%): Repository, API endpoints
- E2E Tests (10%): Critical user flows

### 26.2 Test Coverage Targets
| Layer | Target | Actual |
|-------|--------|--------|
| Services | 80% | [TBD] |
| Controllers | 70% | [TBD] |
| Repositories | 60% | [TBD] |
| Overall | 70% | [TBD] |

### 26.3 Key Test Cases
[Document key test cases with results]

## 27. Quality Attribute Evaluation and Tactics
[Detailed evaluation with evidence for each quality attribute]

## 28. Error Handling, Logging, and Security Considerations
- Global exception handling
- Logging strategy (levels, format, correlation IDs)
- Security measures (JWT, CORS, CSRF, input validation)
- Audit logging for sensitive operations

## 29. Build, Configuration, and Deployment Instructions
### 29.1 Build
```bash
mvn clean install
```

### 29.2 Configuration
- application.yml / application-{env}.yml
- Environment variables
- .env.example template

### 29.3 Deployment
- Docker Compose for local
- Kubernetes manifests for production
- Database migration strategy

## 30. Challenges, Lessons Learned, and Future Improvements
### 30.1 Technical Challenges
### 30.2 Lessons Learned
### 30.3 Future Improvements

## 31. Conclusion and Recommendations

## 32. References and Appendices
- Appendix A: API Documentation (OpenAPI spec)
- Appendix B: Database Schema
- Appendix C: Test Results
- Appendix D: Glossary