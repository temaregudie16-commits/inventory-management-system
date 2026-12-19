# Test Plan - Inventory Management System

## 1. Testing Strategy

### 1.1 Testing Pyramid
- **Unit Tests (70%)**: Service layer, mappers, utilities, domain logic
- **Integration Tests (20%)**: Repository layer, REST endpoints, database
- **End-to-End Tests (10%)**: Critical user flows, UI interactions

### 1.2 Test Environment
- **Unit**: In-memory (H2), Mockito mocks
- **Integration**: TestContainers (PostgreSQL), Spring Boot Test
- **E2E**: TestFX for JavaFX, real backend

### 1.3 Tools
- JUnit 5 (Jupiter)
- Mockito 5
- TestContainers (PostgreSQL)
- Spring Boot Test
- TestFX (JavaFX UI testing)
- JaCoCo (Code coverage)

## 2. Test Coverage Targets

| Module | Unit | Integration | Overall |
|--------|------|-------------|---------|
| inventory-shared | 90% | N/A | 90% |
| inventory-backend | 80% | 60% | 75% |
| inventory-client | 60% | N/A | 60% |
| Demo modules | 50% | N/A | 50% |

## 3. Test Categories

### 3.1 Unit Tests - Shared Module (inventory-shared)
- DTO validation logic
- Enum behavior (isInbound, isOutbound)
- BaseDTO computed fields
- Exception constructors and messages

### 3.2 Unit Tests - Backend Services
```java
// Example test structure
@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {
    @Mock ItemRepository itemRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock ItemMapper itemMapper;

    @InjectMocks ItemServiceImpl itemService;

    @Test void create_ValidDTO_ReturnsCreatedItem() { }
    @Test void create_DuplicateCode_ThrowsValidationException() { }
    @Test void update_NonExistentItem_ThrowsResourceNotFoundException() { }
    @Test void adjustStock_InsufficientQuantity_ThrowsInsufficientStockException() { }
    @Test void search_WithFilters_ReturnsPagedResults() { }
}
```

### 3.3 Unit Tests - Controllers
```java
@WebMvcTest(ItemController.class)
class ItemControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean ItemService itemService;

    @Test void searchItems_ReturnsPagedResponse() throws Exception { }
    @Test void createItem_ValidRequest_ReturnsCreated() throws Exception { }
    @Test void createItem_Unauthorized_Returns401() throws Exception { }
}
```

### 3.4 Integration Tests - Repository Layer
```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Testcontainers
class ItemRepositoryIntegrationTest {
    @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired ItemRepository itemRepository;
    @Autowired CategoryRepository categoryRepository;

    @Test void findLowStockItems_ReturnsCorrectItems() { }
    @Test void searchItems_WithMultipleFilters_ReturnsCorrectResults() { }
    @Test void getTotalInventoryValue_CalculatesCorrectly() { }
}
```

### 3.5 Integration Tests - REST API
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ItemControllerIntegrationTest {
    @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired TestRestTemplate restTemplate;
    @Autowired ItemRepository itemRepository;

    @Test void fullItemLifecycle_CreateReadUpdateDelete() { }
    @Test void stockTransaction_UpdatesItemQuantity() { }
    @Test void concurrentStockAdjustment_HandlesOptimisticLock() { }
}
```

### 3.6 JavaFX UI Tests (TestFX)
```java
@ExtendWith(ApplicationExtension.class)
class ItemsViewTest {
    @Test void addItemDialog_ValidInput_CreatesItem(FxRobot robot) { }
    @Test void searchItems_FiltersResults(FxRobot robot) { }
    @Test void pagination_NavigatesPages(FxRobot robot) { }
}
```

## 4. Key Test Scenarios

### 4.1 Authentication & Authorization
| Scenario | Expected Result |
|----------|-----------------|
| Valid login | Returns JWT tokens, user info |
| Invalid password | 401, increments failed attempts |
| 5 failed attempts | Account locked |
| Expired token | 401, token refresh works |
| Admin accessing user mgmt | 200 OK |
| Viewer accessing user mgmt | 403 Forbidden |

### 4.2 Item Management
| Scenario | Expected Result |
|----------|-----------------|
| Create item with valid data | 201, item in database |
| Create duplicate item code | 409 Conflict |
| Update item quantity | Quantity updated, version incremented |
| Delete item with transactions | 409 or cascade delete |
| Low stock detection | Status changes to LOW_STOCK |
| Out of stock detection | Status changes to OUT_OF_STOCK |

### 4.3 Stock Transactions
| Scenario | Expected Result |
|----------|-----------------|
| Receipt increases stock | Item quantity + qty |
| Issue decreases stock | Item quantity - qty |
| Issue > available stock | 409 InsufficientStock |
| Adjustment increase | Quantity + adjustment |
| Adjustment decrease | Quantity - adjustment |
| Transaction approval | is_approved = true |
| Transaction rejection | Reversed, deleted |

### 4.4 Reporting
| Scenario | Expected Result |
|----------|-----------------|
| Inventory summary | Correct counts, values |
| Transaction report | Correct aggregations |
| Async report generation | 202 Accepted, then download |
| CSV export | Valid CSV format |
| Large dataset | Completes within timeout |

### 4.5 Concurrency
| Scenario | Expected Result |
|----------|-----------------|
| Concurrent stock adjustments | Optimistic lock, retry |
| Concurrent item updates | Version conflict detected |
| Parallel report generation | Thread pool manages load |

## 5. Demo Module Tests

### 5.1 JDBC Demo
- Connection establishment
- CRUD operations with PreparedStatement
- Transaction commit/rollback
- Batch insert performance
- Metadata retrieval

### 5.2 Socket Demo
- Server starts on port 9090
- Client connects/disconnects
- Message exchange (PING, ECHO, QUERY)
- Concurrent clients handled
- Error handling (malformed JSON)

### 5.3 RMI Demo
- Registry binds service
- Client lookup succeeds
- Remote method invocation works
- Exception propagation
- Serialization of DTOs

### 5.4 Servlet Demo
- Servlet lifecycle (init, service, destroy)
- GET/POST/PUT/DELETE handling
- Request parameter parsing
- JSON request/response
- Error handling

## 6. Performance Tests

| Test | Target | Method |
|------|--------|--------|
| API response time (p95) | < 500ms | JMeter/Gatling |
| Concurrent users | 100 | Load test |
| Report generation (10k items) | < 30s | Async test |
| Database query (indexed) | < 50ms | EXPLAIN ANALYZE |
| Memory usage | < 1GB heap | JProfiler |

## 7. Security Tests

- SQL injection attempts (parameterized queries)
- XSS in input fields (validation + encoding)
- JWT token tampering (signature verification)
- Role escalation attempts (authorization checks)
- Password strength enforcement
- CORS policy verification

## 8. Test Data Management

- TestContainers for isolated DB per test class
- @Sql for test data setup
- Factory classes for test object creation
- @DirtiesContext for tests modifying shared state

## 9. Continuous Integration

```yaml
# .github/workflows/test.yml
name: Test
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:16
        env:
          POSTGRES_DB: inventory_db
          POSTGRES_USER: test
          POSTGRES_PASSWORD: test
        ports: ["5432:5432"]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
      - run: mvn clean verify
      - uses: codecov/codecov-action@v3
```

## 10. Defect Tracking

| Severity | Description | SLA |
|----------|-------------|-----|
| Critical | System crash, data loss, security breach | Fix immediately |
| High | Major feature broken, performance degradation | Fix within 1 day |
| Medium | Minor feature issue, UI bug | Fix within 3 days |
| Low | Cosmetic, documentation | Fix within sprint |

## 11. Test Completion Criteria

- All unit tests pass (100%)
- All integration tests pass (100%)
- Code coverage >= 70% overall
- No critical/high severity defects open
- Performance targets met
- Security scan passes
- Demo modules execute successfully