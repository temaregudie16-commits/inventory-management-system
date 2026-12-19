# Running the updated Inventory Management System

## Before starting

1. Extract this ZIP into a new folder. Do not overwrite your current working project.
2. Back up the `inventory_db` database before the first run.
3. Stop any older Inventory Backend already using port `8080` by pressing `Ctrl+C` in the terminal where it is running.

The new Liquibase changeSet `008-create-storage-locations.yaml` is additive. It creates a location table and adds a nullable location reference to existing items. It does not drop or recreate the database.

## Build modules

Open PowerShell at the project root (the folder containing the root `pom.xml`) and run:

```powershell
mvn -pl inventory-shared,inventory-backend,inventory-client -am clean install -DskipTests
```

Run the tests separately:

```powershell
mvn -pl inventory-shared,inventory-backend,inventory-client -am test
```

## Start backend

From the project root:

```powershell
mvn -pl inventory-backend spring-boot:run
```

Backend API: `http://localhost:8080/api`

## Start JavaFX client

Open a second terminal at the same project root:

```powershell
mvn -pl inventory-client javafx:run
```

## Database

Keep the existing PostgreSQL database and credentials from your working `inventory-backend/src/main/resources/application.yml` or environment configuration. Liquibase applies the new changeSet on startup. Do not manually drop tables or reset the database.

## Import file format

Use `inventory-docs/templates/inventory-import-template.csv`. Required columns are:

- `Item Code`
- `Name`
- `Category ID`
- `Unit Price`

Optional columns include Description, Unit of Measure, Quantity, Reorder Level, Max Stock Level, Location, Supplier, Manufacturer, Barcode, Serial Number, Status and Is Asset. Category ID must be an existing category UUID. Invalid rows are returned in the import result while valid rows are saved.
