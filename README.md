# Inventory Management System

**Integrated Semester Project: Advanced Programming & Software Architecture and Design**

## Project Overview

This is a comprehensive Inventory & Asset Management System built as a semester project demonstrating:

- **Advanced Java Programming**: JavaFX, Spring Boot, JDBC, Sockets, RMI, Servlets, Multithreading, File I/O
- **Software Architecture & Design**: Layered Architecture, Design Patterns (Factory, Strategy, Observer, Builder), SOLID Principles, Quality Attributes
- **Full Stack Development**: Desktop Client (JavaFX) + REST API Backend (Spring Boot) + Database (PostgreSQL)

## System Architecture

```
â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”     REST/JSON      â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”     JPA/JDBC      â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
â”‚  JavaFX Client  â”‚ â—„â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â–º â”‚  Spring Boot API â”‚ â—„â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â–º â”‚ PostgreSQL  â”‚
â”‚  (Presentation) â”‚   HTTP/HTTPS        â”‚  (Business Logic)â”‚                    â”‚  Database   â”‚
â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜                     â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜                    â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
        â”‚                                       â”‚                                       â”‚
        â”‚                                       â”‚                                       â”‚
        â–¼                                       â–¼                                       â–¼
â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”                     â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”                 â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
â”‚  Demo Modules   â”‚                     â”‚  Background      â”‚                 â”‚  Migrations â”‚
â”‚  (JDBC, Socket, â”‚                     â”‚  Processing      â”‚                 â”‚  (Liquibase)â”‚
â”‚   RMI, Servlet) â”‚                     â”‚  (Async/Reports) â”‚                 â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜                     â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
```

## Module Structure

```
inventory-management-system/
â”œâ”€â”€ inventory-shared/          # Shared DTOs, enums, exceptions, API contracts
â”œâ”€â”€ inventory-backend/         # Spring Boot REST API
â”œâ”€â”€ inventory-client/          # JavaFX Desktop Application
â”œâ”€â”€ inventory-jdbc-demo/       # Direct JDBC Programming Demo
â”œâ”€â”€ inventory-socket-demo/     # TCP Socket Client-Server Demo
â”œâ”€â”€ inventory-rmi-demo/        # Java RMI Remote Method Invocation Demo
â”œâ”€â”€ inventory-servlet-demo/    # Java Servlet API Demo
â””â”€â”€ inventory-docs/            # Documentation, Architecture, Reports
```

## Technology Stack

| Layer | Technology | Version |
|-------|------------|---------|
| **Language** | Java | 21 |
| **Build** | Maven | 3.9+ |
| **Desktop UI** | JavaFX | 21.0.6 |
| **Backend** | Spring Boot | 3.3.2 |
| **Database** | PostgreSQL | 16+ |
| **ORM** | Spring Data JPA / Hibernate | 6.5+ |
| **Migration** | Liquibase | 4.29+ |
| **Security** | Spring Security + JWT | 6.3+ |
| **Mapping** | MapStruct | 1.5.5 |
| **Logging** | SLF4J + Logback | 2.0.16 |
| **Testing** | JUnit 5, Mockito, TestContainers | 5.11+ |

## Features

### Core Functionality
- âœ… User Authentication & Authorization (JWT, Role-based: Admin, Manager, Staff, Viewer)
- âœ… Item/Asset Management (CRUD, Categories, Stock Tracking)
- âœ… Stock Transactions (Receipt, Issue, Adjustment, Transfer, Return, Damage)
- âœ… Search, Filter, Sort, Pagination
- âœ… Low Stock Alerts & Notifications
- âœ… Reporting (Inventory Summary, Transaction Reports)
- âœ… File Import/Export (CSV, Excel, PDF)

### Advanced Programming Demos
- âœ… **JDBC**: Direct database operations with PreparedStatements, Transactions, Batch Operations
- âœ… **Sockets**: TCP Client-Server communication with JSON messaging
- âœ… **RMI**: Remote Method Invocation with Registry
- âœ… **Servlets**: HTTP Request/Response handling, lifecycle
- âœ… **Multithreading**: Async report generation, background processing
- âœ… **File I/O**: Stream-based import/export with validation

### Architecture & Design
- âœ… **Layered Architecture**: Presentation, Service, Repository, Domain, Database
- âœ… **Design Patterns**:
  - Factory Method (DTO/Entity creation)
  - Builder (Complex DTOs, Reports)
  - Strategy (Report generation, Export formats)
  - Observer (Low stock notifications)
  - Adapter (External API integration)
- âœ… **SOLID Principles**: Applied throughout
- âœ… **Quality Attributes**: Performance, Security, Reliability, Maintainability, Testability

## Getting Started

### Prerequisites
- Java 21 JDK
- Maven 3.9+
- PostgreSQL 16+
- JavaFX 21 runtime (included in Maven dependencies)

### Database Setup
```sql
CREATE DATABASE inventory_db;
CREATE USER inventory_user WITH ENCRYPTED PASSWORD 'CHANGE_ME_LOCAL_PASSWORD';
GRANT ALL PRIVILEGES ON DATABASE inventory_db TO inventory_user;
```

### Build & Run

#### 1. Build All Modules
```bash
cd inventory-management-system
mvn clean install
```

#### 2. Start Backend
```bash
cd inventory-backend
mvn spring-boot:run
```
Backend runs on `http://localhost:8080/api`

#### 3. Start JavaFX Client
```bash
cd inventory-client
mvn javafx:run
```

#### 4. Run Demo Modules
```bash
# JDBC Demo
cd inventory-jdbc-demo
mvn exec:java -Dexec.mainClass="com.university.inventory.jdbc.demo.JdbcDemo"

# Socket Demo (Terminal 1 - Server)
cd inventory-socket-demo
mvn exec:java -Dexec.mainClass="com.university.inventory.socket.demo.SocketServer"

# Socket Demo (Terminal 2 - Client)
cd inventory-socket-demo
mvn exec:java -Dexec.mainClass="com.university.inventory.socket.demo.SocketClient"

# RMI Demo (Terminal 1 - Server)
cd inventory-rmi-demo
mvn exec:java -Dexec.mainClass="com.university.inventory.rmi.demo.RmiServer"

# RMI Demo (Terminal 2 - Client)
cd inventory-rmi-demo
mvn exec:java -Dexec.mainClass="com.university.inventory.rmi.demo.RmiClient"
```

### Default Credentials
| Role | Username | Password |
|------|----------|----------|
| Admin | admin | admin123 |
| Manager | manager | manager123 |
| Staff | staff | staff123 |
| Viewer | viewer | viewer123 |

## API Endpoints

### Authentication
- `POST /api/auth/login` - User login
- `POST /api/auth/register` - User registration
- `POST /api/auth/refresh` - Refresh access token
- `GET /api/auth/me` - Get current user

### Categories
- `GET /api/categories` - Search categories (paginated)
- `GET /api/categories/active` - Get all active categories
- `GET /api/categories/{id}` - Get category by ID
- `POST /api/categories` - Create category (Admin/Manager)
- `PUT /api/categories/{id}` - Update category (Admin/Manager)
- `DELETE /api/categories/{id}` - Delete category (Admin)

### Items
- `GET /api/items` - Search items (paginated, filtered)
- `GET /api/items/low-stock` - Get low stock items
- `GET /api/items/out-of-stock` - Get out of stock items
- `GET /api/items/category/{id}` - Get items by category
- `GET /api/items/code/{code}` - Get item by code
- `GET /api/items/barcode/{barcode}` - Get item by barcode
- `GET /api/items/{id}` - Get item by ID
- `POST /api/items` - Create item
- `PUT /api/items/{id}` - Update item
- `DELETE /api/items/{id}` - Delete item (Admin)
- `GET /api/items/reports/summary` - Inventory summary report
- `POST /api/items/{id}/adjust-stock` - Adjust stock level

### Transactions
- `GET /api/transactions` - Search transactions (paginated)
- `GET /api/transactions/item/{id}` - Get transactions for item
- `GET /api/transactions/{id}` - Get transaction by ID
- `POST /api/transactions` - Create transaction
- `PUT /api/transactions/{id}` - Update transaction
- `DELETE /api/transactions/{id}` - Delete transaction (Admin)
- `POST /api/transactions/{id}/approve` - Approve transaction
- `POST /api/transactions/{id}/reject` - Reject transaction
- `GET /api/transactions/reports/transactions` - Transaction report

### Users
- `GET /api/users` - Search users (paginated)
- `GET /api/users/active` - Get all active users
- `GET /api/users/{id}` - Get user by ID
- `POST /api/users` - Create user (Admin)
- `PUT /api/users/{id}` - Update user
- `DELETE /api/users/{id}` - Delete user (Admin)
- `POST /api/users/{id}/change-password` - Change password
- `POST /api/users/{id}/reset-password` - Reset password (Admin)
- `POST /api/users/{id}/lock` - Lock user (Admin)
- `POST /api/users/{id}/unlock` - Unlock user (Admin)

## Project Documentation

See `inventory-docs/` for:
- [Technical Report Template](inventory-docs/TECHNICAL_REPORT_TEMPLATE.md)
- [Architecture Decision Records](inventory-docs/adr/)
- [Database Design](inventory-docs/database/)
- [API Documentation](inventory-docs/api/)
- [Test Plan](inventory-docs/testing/)

## Assessment Criteria Coverage

| Criterion | Weight | Implementation |
|-----------|--------|----------------|
| Problem Identification & Requirements | 10% | Complete requirements analysis in docs |
| Architecture, UML & Quality Attributes | 15% | Layered arch, UML diagrams, 4+ quality attrs |
| Design Principles & Patterns | 15% | SOLID, 4+ patterns (Factory, Strategy, Observer, Builder) |
| Advanced Java Programming | 20% | JavaFX, JDBC, Sockets, RMI, Servlets, Multithreading, File I/O |
| Spring Boot, REST, DB, JDBC | 15% | Full REST API, JPA, Liquibase, PostgreSQL |
| Networking, Sockets, RMI, Concurrency | 10% | Dedicated demo modules + integrated async |
| Testing & QA | 5% | Unit, Integration, API tests with JUnit/Mockito |
| Documentation & Repository | 5% | Comprehensive docs, Git history, README |
| Presentation & Understanding | 5% | Demo scripts, architecture explanations |

## License

Educational project for academic purposes.

## Team

- Group Members: [Add your team members here]
- Course: Advanced Programming and Software Architecture and Design
- Semester: [Current Semester]
