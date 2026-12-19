# Project Structure Summary

## Inventory Management System - Complete Project Structure

```
inventory-management-system/
├── .gitignore                          # Git ignore rules
├── .env.example                        # Environment variables template
├── docker-compose.yml                  # Local development stack
├── pom.xml                             # Parent Maven POM
├── README.md                           # Project documentation
│
├── inventory-shared/                   # Shared DTOs, enums, exceptions, API
│   ├── pom.xml
│   └── src/main/java/com/university/inventory/shared/
│       ├── dto/                        # Data Transfer Objects
│       │   ├── BaseDTO.java
│       │   ├── CategoryDTO.java
│       │   ├── ItemDTO.java
│       │   ├── TransactionDTO.java
│       │   ├── UserDTO.java
│       │   ├── AuthDTO.java
│       │   ├── InventorySummaryReportDTO.java
│       │   └── TransactionReportDTO.java
│       ├── enumtype/                   # Enumerations
│       │   ├── UserRole.java
│       │   ├── ItemStatus.java
│       │   └── TransactionType.java
│       ├── exception/                  # Custom Exceptions
│       │   ├── InventoryException.java
│       │   ├── ResourceNotFoundException.java
│       │   ├── ValidationException.java
│       │   ├── UnauthorizedException.java
│       │   ├── ConcurrencyException.java
│       │   ├── BusinessRuleException.java
│       │   └── InsufficientStockException.java
│       └── api/                        # API Contracts
│           ├── PageRequestDTO.java
│           ├── PageResponseDTO.java
│           ├── SearchCriteriaDTO.java
│           └── ApiErrorResponseDTO.java
│
├── inventory-backend/                  # Spring Boot REST API
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/com/university/inventory/backend/
│       │   │   ├── InventoryBackendApplication.java
│       │   │   ├── config/
│       │   │   │   ├── SecurityConfig.java
│       │   │   │   └── AsyncConfig.java
│       │   │   ├── controller/
│       │   │   │   ├── AuthController.java
│       │   │   │   ├── CategoryController.java
│       │   │   │   ├── ItemController.java
│       │   │   │   ├── TransactionController.java
│       │   │   │   └── UserController.java
│       │   │   ├── entity/
│       │   │   │   ├── User.java
│       │   │   │   ├── Category.java
│       │   │   │   ├── Item.java
│       │   │   │   └── Transaction.java
│       │   │   ├── repository/
│       │   │   │   ├── UserRepository.java
│       │   │   │   ├── CategoryRepository.java
│       │   │   │   ├── ItemRepository.java
│       │   │   │   └── TransactionRepository.java
│       │   │   ├── service/
│       │   │   │   ├── CategoryService.java / Impl
│       │   │   │   ├── ItemService.java / Impl
│       │   │   │   ├── TransactionService.java / Impl
│       │   │   │   ├── UserService.java / Impl
│       │   │   │   ├── ReportService.java / Impl
│       │   │   │   └── FileService.java / Impl
│       │   │   ├── mapper/
│       │   │   │   ├── CategoryMapper.java
│       │   │   │   ├── ItemMapper.java
│       │   │   │   ├── TransactionMapper.java
│       │   │   │   └── UserMapper.java
│       │   │   ├── security/
│       │   │   │   ├── JwtUtil.java
│       │   │   │   ├── JwtAuthenticationFilter.java
│       │   │   │   ├── JwtAuthenticationEntryPoint.java
│       │   │   │   └── UserDetailsServiceImpl.java
│       │   │   ├── exception/
│       │   │   │   └── GlobalExceptionHandler.java
│       │   │   └── util/
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/       # Liquibase migrations
│       │           ├── db.changelog-master.yaml
│       │           └── changelog/
│       │               ├── 001-create-users-table.yaml
│       │               ├── 002-create-categories-table.yaml
│       │               ├── 003-create-items-table.yaml
│       │               ├── 004-create-transactions-table.yaml
│       │               ├── 005-create-indexes.yaml
│       │               └── 006-insert-default-data.yaml
│       └── test/
│           └── java/com/university/inventory/backend/
│
├── inventory-client/                   # JavaFX Desktop Application
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/university/inventory/client/
│       │   │   ├── InventoryApplication.java
│       │   │   ├── config/
│       │   │   │   └── AppConfig.java
│       │   │   ├── controller/
│       │   │   │   ├── LoginController.java
│       │   │   │   ├── MainController.java
│       │   │   │   └── ItemsController.java
│       │   │   ├── service/
│       │   │   │   └── ApiService.java
│       │   │   ├── util/
│       │   │   │   └── SessionManager.java
│       │   │   └── view/               # Additional views
│       │   └── resources/
│       │       ├── com/university/inventory/client/
│       │       │   ├── fxml/
│       │       │   │   ├── login.fxml
│       │       │   │   ├── main.fxml
│       │       │   │   ├── dashboard.fxml
│       │       │   │   └── items.fxml
│       │       │   ├── css/
│       │       │   │   └── app.css
│       │       │   └── images/
│       └── test/
│           └── java/com/university/inventory/client/
│
├── inventory-jdbc-demo/                # Direct JDBC Demo
│   ├── pom.xml
│   └── src/main/java/com/university/inventory/jdbc/demo/
│       ├── JdbcDemo.java
│       └── resources/jdbc-demo.properties
│
├── inventory-socket-demo/              # TCP Socket Demo
│   ├── pom.xml
│   └── src/main/java/com/university/inventory/socket/demo/
│       ├── SocketServer.java
│       └── SocketClient.java
│
├── inventory-rmi-demo/                 # Java RMI Demo
│   ├── pom.xml
│   └── src/main/java/com/university/inventory/rmi/demo/
│       ├── InventoryService.java       # Remote Interface
│       ├── InventoryServiceImpl.java   # Implementation
│       ├── RmiServer.java
│       └── RmiClient.java
│
├── inventory-servlet-demo/             # Java Servlet Demo
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/university/inventory/servlet/demo/
│       │   │   └── InventoryServlet.java
│       │   ├── webapp/
│       │   │   ├── index.html          # Interactive test page
│       │   │   └── WEB-INF/web.xml
│
└── inventory-docs/                     # Documentation
    ├── TECHNICAL_REPORT_TEMPLATE.md    # Report template (32 sections)
    ├── README.md
    ├── adr/                            # Architecture Decision Records
    │   ├── 001-architectural-style.md
    │   ├── 002-technology-stack.md
    │   └── 003-design-patterns.md
    ├── database/
    │   ├── schema.sql                  # Complete DDL
    │   └── er-diagram.puml             # ER Diagram (PlantUML)
    ├── api/
    │   └── API_DOCUMENTATION.md        # Complete API docs
    ├── testing/
    │   └── TEST_PLAN.md                # Comprehensive test plan
    └── uml/
        ├── class-diagram.puml          # Class diagram
        ├── use-case.puml               # Use case diagram
        ├── deployment.puml             # Deployment diagram
        └── sequences/
            ├── login.puml
            ├── create-item.puml
            ├── stock-transaction.puml
            └── async-report.puml
```

## Module Dependencies

```
inventory-shared (independent)
    ↑
inventory-backend (depends on shared)
    ↑
inventory-client (depends on shared)

Demo modules (independent, each depends on shared):
- inventory-jdbc-demo
- inventory-socket-demo
- inventory-rmi-demo
- inventory-servlet-demo
```

## Technology Versions

| Technology | Version |
|------------|---------|
| Java | 21 |
| Maven | 3.9+ |
| Spring Boot | 3.3.2 |
| JavaFX | 21.0.6 |
| PostgreSQL | 16 |
| Hibernate | 6.5+ |
| MapStruct | 1.5.5 |
| Lombok | 1.18.34 |
| JUnit | 5.11 |
| Mockito | 5.12 |
| TestContainers | 1.20 |
| Jackson | 2.17 |
| Liquibase | 4.29+ |

## Quick Start Commands

```bash
# 1. Clone and navigate
cd inventory-management-system

# 2. Start database
docker-compose up -d postgres

# 3. Build all modules
mvn clean install -DskipTests

# 4. Start backend
cd inventory-backend && mvn spring-boot:run

# 5. In new terminal, start client
cd inventory-client && mvn javafx:run

# 6. Run demos (each in separate terminal)
cd inventory-jdbc-demo && mvn exec:java -Dexec.mainClass="com.university.inventory.jdbc.demo.JdbcDemo"
cd inventory-socket-demo && mvn exec:java -Dexec.mainClass="com.university.inventory.socket.demo.SocketServer"
cd inventory-socket-demo && mvn exec:java -Dexec.mainClass="com.university.inventory.socket.demo.SocketClient"
cd inventory-rmi-demo && mvn exec:java -Dexec.mainClass="com.university.inventory.rmi.demo.RmiServer"
cd inventory-rmi-demo && mvn exec:java -Dexec.mainClass="com.university.inventory.rmi.demo.RmiClient"
```

## Default Credentials

| Role | Username | Password |
|------|----------|----------|
| Admin | admin | admin123 |
| Manager | manager | manager123 |
| Staff | staff | staff123 |
| Viewer | viewer | viewer123 |

## Course Requirements Coverage

| Requirement | Implementation |
|-------------|----------------|
| JavaFX Desktop UI | ✅ inventory-client |
| Spring Boot REST API | ✅ inventory-backend |
| PostgreSQL + JPA | ✅ Liquibase migrations, entities |
| JDBC Demo | ✅ inventory-jdbc-demo |
| Socket Programming | ✅ inventory-socket-demo |
| Java RMI | ✅ inventory-rmi-demo |
| Servlet API | ✅ inventory-servlet-demo |
| Multithreading/Async | ✅ @Async, CompletableFuture |
| File I/O | ✅ CSV/Excel/PDF import/export |
| Design Patterns | ✅ Factory, Builder, Strategy, Observer |
| SOLID Principles | ✅ Throughout codebase |
| Quality Attributes | ✅ Perf, Security, Reliability, Maintainability |
| Testing | ✅ Unit, Integration, E2E with TestFX |
| Documentation | ✅ 32-section template, ADRs, UML |