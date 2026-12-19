# API Documentation

**Inventory Management System - REST API**

Base URL: `http://localhost:8080/api`

## Authentication

All endpoints (except `/auth/**`) require JWT Bearer token:
```
Authorization: Bearer <access_token>
```

## Error Response Format

```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/items",
  "errorCode": "VALIDATION_ERROR",
  "validationErrors": {
    "fieldName": "Error message"
  }
}
```

## Endpoints

### Authentication

#### Login
```
POST /auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123",
  "rememberMe": false
}
```

Response (200):
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": "uuid",
    "username": "admin",
    "email": "admin@inventory.local",
    "fullName": "System Administrator",
    "role": "ADMIN",
    "isActive": true
  }
}
```

#### Refresh Token
```
POST /auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

#### Get Current User
```
GET /auth/me
Authorization: Bearer <token>
```

---

### Categories

#### Search Categories
```
POST /categories
Content-Type: application/json
Authorization: Bearer <token>

{
  "keyword": "electronics",
  "page": 0,
  "size": 20,
  "sortBy": "name",
  "sortDirection": "asc"
}
```

Response (200):
```json
{
  "content": [
    {
      "id": "uuid",
      "name": "Electronics",
      "description": "Electronic devices",
      "iconName": "laptop",
      "sortOrder": 1,
      "isActive": true,
      "createdAt": "2024-01-01T00:00:00",
      "updatedAt": "2024-01-01T00:00:00"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "empty": false
}
```

#### Get All Active Categories
```
GET /categories/active
Authorization: Bearer <token>
```

#### Get Category by ID
```
GET /categories/{id}
Authorization: Bearer <token>
```

#### Create Category (ADMIN, MANAGER)
```
POST /categories
Content-Type: application/json
Authorization: Bearer <token>

{
  "name": "New Category",
  "description": "Description",
  "iconName": "box",
  "sortOrder": 5,
  "isActive": true
}
```

#### Update Category (ADMIN, MANAGER)
```
PUT /categories/{id}
Content-Type: application/json
Authorization: Bearer <token>

{
  "name": "Updated Name",
  "description": "Updated description"
}
```

#### Delete Category (ADMIN)
```
DELETE /categories/{id}
Authorization: Bearer <token>
```

---

### Items

#### Search Items
```
POST /items
Content-Type: application/json
Authorization: Bearer <token>

{
  "keyword": "laptop",
  "categoryId": "uuid",
  "status": "ACTIVE",
  "isLowStock": false,
  "isAsset": null,
  "minPrice": 100,
  "maxPrice": 1000,
  "minQuantity": 0,
  "maxQuantity": 100,
  "location": "Warehouse A",
  "supplier": "TechCorp",
  "page": 0,
  "size": 20,
  "sortBy": "name",
  "sortDirection": "asc"
}
```

#### Get Low Stock Items
```
GET /items/low-stock
Authorization: Bearer <token>
```

#### Get Out of Stock Items
```
GET /items/out-of-stock
Authorization: Bearer <token>
```

#### Get Items by Category
```
GET /items/category/{categoryId}
Authorization: Bearer <token>
```

#### Get Item by Code
```
GET /items/code/{itemCode}
Authorization: Bearer <token>
```

#### Get Item by Barcode
```
GET /items/barcode/{barcode}
Authorization: Bearer <token>
```

#### Get Item by ID
```
GET /items/{id}
Authorization: Bearer <token>
```

#### Create Item (ADMIN, MANAGER, STAFF)
```
POST /items
Content-Type: application/json
Authorization: Bearer <token>

{
  "itemCode": "LAP-001",
  "name": "Dell Laptop",
  "description": "15 inch business laptop",
  "categoryId": "uuid",
  "unitOfMeasure": "PCS",
  "unitPrice": 1299.99,
  "quantity": 10,
  "reorderLevel": 5,
  "maxStockLevel": 50,
  "location": "Warehouse A",
  "supplier": "Dell",
  "manufacturer": "Dell Technologies",
  "barcode": "1234567890123",
  "serialNumber": "SN123456",
  "isAsset": true,
  "isActive": true
}
```

#### Update Item (ADMIN, MANAGER, STAFF)
```
PUT /items/{id}
Content-Type: application/json
Authorization: Bearer <token>

{
  "name": "Updated Name",
  "quantity": 15,
  "reorderLevel": 5
}
```

#### Delete Item (ADMIN)
```
DELETE /items/{id}
Authorization: Bearer <token>
```

#### Adjust Stock (ADMIN, MANAGER)
```
POST /items/{id}/adjust-stock?quantityChange=5&reason=Inventory+count+adjustment
Authorization: Bearer <token>
```

#### Inventory Summary Report (ADMIN, MANAGER)
```
GET /items/reports/summary
Authorization: Bearer <token>
```

---

### Transactions

#### Search Transactions
```
POST /transactions
Content-Type: application/json
Authorization: Bearer <token>

{
  "itemId": "uuid",
  "transactionType": "RECEIPT",
  "performedById": "uuid",
  "startDate": "2024-01-01T00:00:00",
  "endDate": "2024-12-31T23:59:59",
  "isApproved": true,
  "page": 0,
  "size": 20,
  "sortBy": "transactionDate",
  "sortDirection": "desc"
}
```

#### Get Transactions by Item
```
GET /transactions/item/{itemId}
Authorization: Bearer <token>
```

#### Get Transaction by ID
```
GET /transactions/{id}
Authorization: Bearer <token>
```

#### Create Transaction (ADMIN, MANAGER, STAFF)
```
POST /transactions
Content-Type: application/json
Authorization: Bearer <token>

{
  "itemId": "uuid",
  "transactionType": "RECEIPT",
  "quantity": 50,
  "unitCost": 1200.00,
  "totalCost": 60000.00,
  "referenceNumber": "PO-2024-001",
  "notes": "Monthly restock",
  "sourceLocation": "Supplier Warehouse",
  "destinationLocation": "Main Warehouse",
  "transactionDate": "2024-01-15T10:00:00"
}
```

#### Update Transaction (ADMIN, MANAGER)
```
PUT /transactions/{id}
Content-Type: application/json
Authorization: Bearer <token>

{
  "quantity": 55,
  "notes": "Updated quantity"
}
```

#### Delete Transaction (ADMIN)
```
DELETE /transactions/{id}
Authorization: Bearer <token>
```

#### Approve Transaction (ADMIN, MANAGER)
```
POST /transactions/{id}/approve
Authorization: Bearer <token>
```

#### Reject Transaction (ADMIN, MANAGER)
```
POST /transactions/{id}/reject
Authorization: Bearer <token>
```

#### Transaction Report (ADMIN, MANAGER)
```
GET /transactions/reports/transactions?startDate=2024-01-01T00:00:00&endDate=2024-12-31T23:59:59
Authorization: Bearer <token>
```

---

### Users

#### Search Users (ADMIN)
```
POST /users
Content-Type: application/json
Authorization: Bearer <token>

{
  "keyword": "john",
  "page": 0,
  "size": 20
}
```

#### Get All Active Users (ADMIN, MANAGER)
```
GET /users/active
Authorization: Bearer <token>
```

#### Get User by ID
```
GET /users/{id}
Authorization: Bearer <token>
```

#### Create User (ADMIN)
```
POST /users
Content-Type: application/json
Authorization: Bearer <token>

{
  "username": "newuser",
  "email": "newuser@company.com",
  "password": "SecurePass123",
  "fullName": "New User",
  "phoneNumber": "+1234567890",
  "role": "STAFF",
  "isActive": true
}
```

#### Update User (ADMIN, or own account)
```
PUT /users/{id}
Content-Type: application/json
Authorization: Bearer <token>

{
  "fullName": "Updated Name",
  "email": "newemail@company.com",
  "role": "MANAGER"
}
```

#### Delete User (ADMIN)
```
DELETE /users/{id}
Authorization: Bearer <token>
```

#### Change Own Password
```
POST /users/{id}/change-password?oldPassword=old&newPassword=new
Authorization: Bearer <token>
```

#### Reset User Password (ADMIN)
```
POST /users/{id}/reset-password?newPassword=TempPass123
Authorization: Bearer <token>
```

#### Lock User (ADMIN)
```
POST /users/{id}/lock
Authorization: Bearer <token>
```

#### Unlock User (ADMIN)
```
POST /users/{id}/unlock
Authorization: Bearer <token>
```

---

## Data Models

### CategoryDTO
```json
{
  "id": "uuid",
  "name": "string",
  "description": "string",
  "iconName": "string",
  "sortOrder": "integer",
  "isActive": "boolean",
  "createdAt": "datetime",
  "updatedAt": "datetime",
  "createdBy": "string",
  "updatedBy": "string",
  "version": "integer"
}
```

### ItemDTO
```json
{
  "id": "uuid",
  "itemCode": "string",
  "name": "string",
  "description": "string",
  "categoryId": "uuid",
  "category": "CategoryDTO",
  "unitOfMeasure": "string",
  "unitPrice": "decimal",
  "quantity": "integer",
  "reorderLevel": "integer",
  "maxStockLevel": "integer",
  "location": "string",
  "supplier": "string",
  "manufacturer": "string",
  "barcode": "string",
  "serialNumber": "string",
  "status": "ACTIVE|LOW_STOCK|OUT_OF_STOCK|DISCONTINUED|PENDING_REORDER",
  "isActive": "boolean",
  "isAsset": "boolean",
  "isLowStock": "boolean",
  "totalValue": "decimal",
  "createdAt": "datetime",
  "updatedAt": "datetime"
}
```

### TransactionDTO
```json
{
  "id": "uuid",
  "itemId": "uuid",
  "item": "ItemDTO",
  "transactionType": "RECEIPT|ISSUE|ADJUSTMENT_INCREASE|ADJUSTMENT_DECREASE|TRANSFER_IN|TRANSFER_OUT|RETURN|DAMAGE|INITIAL_STOCK",
  "quantity": "integer",
  "unitCost": "decimal",
  "totalCost": "decimal",
  "referenceNumber": "string",
  "notes": "string",
  "sourceLocation": "string",
  "destinationLocation": "string",
  "transactionDate": "datetime",
  "performedById": "uuid",
  "performedByName": "string",
  "approvedById": "uuid",
  "approvedByName": "string",
  "approvedAt": "datetime",
  "isApproved": "boolean",
  "createdAt": "datetime",
  "updatedAt": "datetime"
}
```

### UserDTO
```json
{
  "id": "uuid",
  "username": "string",
  "email": "string",
  "fullName": "string",
  "phoneNumber": "string",
  "role": "ADMIN|MANAGER|STAFF|VIEWER",
  "isActive": "boolean",
  "isLocked": "boolean",
  "failedLoginAttempts": "integer",
  "lastLoginAt": "datetime",
  "createdAt": "datetime",
  "updatedAt": "datetime"
}
```

### InventorySummaryReportDTO
```json
{
  "reportDate": "datetime",
  "totalCategories": "integer",
  "totalItems": "integer",
  "activeItems": "integer",
  "lowStockItems": "integer",
  "outOfStockItems": "integer",
  "totalInventoryValue": "decimal",
  "totalAssetValue": "decimal",
  "categorySummaries": [],
  "alerts": []
}
```

### TransactionReportDTO
```json
{
  "reportDate": "datetime",
  "startDate": "datetime",
  "endDate": "datetime",
  "totalTransactions": "integer",
  "totalInboundValue": "decimal",
  "totalOutboundValue": "decimal",
  "netValue": "decimal",
  "typeSummaries": [],
  "dailySummaries": [],
  "topItems": []
}
```

## Transaction Types

| Type | Direction | Description |
|------|-----------|-------------|
| RECEIPT | Inbound | Stock received from supplier |
| ISSUE | Outbound | Stock issued to department/user |
| ADJUSTMENT_INCREASE | Inbound | Positive inventory adjustment |
| ADJUSTMENT_DECREASE | Outbound | Negative inventory adjustment |
| TRANSFER_IN | Inbound | Stock transferred from another location |
| TRANSFER_OUT | Outbound | Stock transferred to another location |
| RETURN | Inbound | Returned items |
| DAMAGE | Outbound | Damaged/lost items written off |
| INITIAL_STOCK | Inbound | Initial stock entry |

## Item Statuses

| Status | Condition |
|--------|-----------|
| ACTIVE | quantity > reorder_level |
| LOW_STOCK | 0 < quantity <= reorder_level |
| OUT_OF_STOCK | quantity == 0 |
| DISCONTINUED | isActive == false |
| PENDING_REORDER | Manual flag for reorder |

## User Roles

| Role | Permissions |
|------|-------------|
| ADMIN | Full access to all endpoints |
| MANAGER | Items, Transactions, Categories, Reports, Users (view) |
| STAFF | Items (CRUD), Transactions (create/view), Categories (view) |
| VIEWER | Read-only access to Items, Transactions, Categories, Reports |

## Rate Limiting

- Default: 100 requests/minute per IP
- Auth endpoints: 10 requests/minute
- Report generation: 5 requests/minute

## Versioning

Current version: v1
URL pattern: `/api/v1/...` (future)

## Changelog

### v1.0.0 (Current)
- Initial release
- Full CRUD for Items, Categories, Transactions, Users
- JWT Authentication
- Role-based Authorization
- Reporting (Inventory, Transactions)
- File Import/Export
- Async Report Generation