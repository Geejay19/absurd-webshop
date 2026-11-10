# Main Service

The **Main Service** is the current backend service for the Absurd Webshop. It provides REST endpoints for managing webshop products and stores product data persistently in PostgreSQL.

This README records the weekly development progress and the features added to this service.

## Service Architecture

The application follows a layered architecture:

```text
API Client
    ↓
ProductController
    ↓
ProductService
    ↓
ProductRepository
    ↓
PostgreSQL
```

Each layer has a separate responsibility:

- `ProductController` handles HTTP requests and responses.
- `ProductService` contains application and business logic.
- `ProductRepository` provides database access.
- PostgreSQL stores product data persistently.

## Weekly Progress

### Week 1: Initial Spring Boot Service

The first version of the Main Service was created using Spring Boot and Gradle.

Features added:

- Created the Spring Boot application
- Configured the project with Java and Gradle
- Added Spring Web support
- Created the first REST controller
- Implemented the welcome endpoint
- Started the application using the Gradle wrapper
- Tested the endpoint in a browser and Bruno

Endpoint added:

```http
GET /
```

Example response:

```text
Welcome to the Absurd Webshop
```

### Week 2: Product REST API

The service was extended with REST endpoints for managing products.

Features added:

- Created the `Product` model
- Created `ProductController`
- Added temporary in-memory product storage
- Added automatic product ID generation
- Added example products during application startup
- Implemented product CRUD operations
- Added appropriate HTTP response status codes
- Created and tested Bruno requests
- Deployed and tested the service on the course VM

Endpoints added:

```http
GET /products
GET /products/{id}
POST /products
PUT /products/{id}
PATCH /products/{id}
DELETE /products/{id}
```

Supported responses include:

- `200 OK` for successful retrieval and updates
- `201 Created` when a product is created
- `204 No Content` when a product is deleted
- `404 Not Found` when a requested product does not exist

At this stage, products were stored in a Java `HashMap`. Product data disappeared whenever the application restarted.

### Week 3: PostgreSQL Database Integration

The in-memory product storage was replaced with a PostgreSQL database.

Features added:

- Added PostgreSQL using Docker Compose
- Added a persistent Docker volume for database data
- Added Spring Data JPA
- Added the PostgreSQL JDBC driver
- Configured the database connection in `application.properties`
- Converted `Product` into a JPA entity
- Added automatic database-generated product IDs
- Created `ProductRepository`
- Created `ProductService`
- Updated `ProductController` to use the service layer
- Removed the in-memory `HashMap`
- Verified product records using SQLTools
- Confirmed that product data survives Spring Boot restarts
- Deployed PostgreSQL and the updated service to the course VM
- Verified database persistence on the VM

The service now uses the following request flow:

```text
Bruno
    ↓ HTTP request
ProductController
    ↓
ProductService
    ↓
ProductRepository
    ↓
Hibernate and Spring Data JPA
    ↓
PostgreSQL
```

### Week 8: Order Status and Query-Parameter Filtering

Orders were given a status, and the order list endpoint was extended with optional, combinable query-parameter filters.

Features added:

- Added `OrderStatus` enum (`PENDING`, `PAID`, `SHIPPED`, `CANCELLED`) in the `order` package
- Added `status` to `Order`, mapped with `@Enumerated(EnumType.STRING)`, not `ORDINAL` — storing the name keeps the database immune to the enum being reordered later
- Added `createdAt` to `Order`, populated with `@CreationTimestamp`
- New orders default to `PENDING`, assigned in `OrderService.create` — `CreateOrderRequest` has no `status` field, because the consumer has no business choosing it
- Replaced the single `findByUsername` handler/query with one JPQL query, `OrderRepository.findFiltered`, using the `(:param IS NULL OR column = :param)` pattern so both filters are optional and combinable without a method per combination
- `status` is compared as a cast `String` and `since` as a cast `timestamp` in the query, because PostgreSQL cannot infer a type for a bind parameter that only appears in an `IS NULL` check
- `OrderController.list` binds `status` as `OrderStatus` (so `?status=BANANA` is rejected with `400` before the query ever runs) and `since` as `Instant`, both `@RequestParam(required = false)`
- Results are ordered newest first (`ORDER BY createdAt DESC`)
- Updated `OrderEndpointTest` and the Bruno `Orders` collection for the new field and the new filter requests

Endpoint changed:

```http
GET /api/v1/orders
GET /api/v1/orders?status=PENDING
GET /api/v1/orders?since=2025-09-01T00:00:00Z
GET /api/v1/orders?status=PAID&since=2025-09-01T00:00:00Z
```

#### The counting exercise: what one field cost

One field — `status` on `OrderResponse` — was added this lesson. Here is everywhere that single field touched, honestly tallied:

1. `OrderStatus` — a brand new enum type
2. `Order` — new `status` column, new `createdAt` column (needed for the `since` filter and ordering)
3. `OrderResponse` — the new `status` and `createdAt` record components, and the `from(Order)` mapping line
4. `OrderService.create` — assigning the `PENDING` default
5. `OrderRepository` — the old single-filter `findByUsername` method was deleted entirely and replaced with `findFiltered`, carrying both new parameters
6. `OrderController` — the old `findAll` handler was deleted and replaced with `list`, now taking two `@RequestParam`s
7. The local and VM databases — `orders` needed a destructive `docker compose down -v && up -d` rebuild to pick up the new columns
8. Every test in `OrderEndpointTest` that asserts on the order response shape, plus new tests for the filters and the `400` on a bad status
9. Every Bruno request under `Orders/` — existing requests gained a `status` assertion, and three new requests were added just to exercise the filters
10. The invisible one: every consumer of `GET /api/v1/orders` and `GET /api/v1/orders/{id}` now receives `status` and `createdAt` whether it asked for them or not

That was one field, on a graph this service fully controls, with effectively one consumer (the customer's own order list). It still touched ten places, one of them destructive (the DB rebuild) and one of them invisible (every existing caller over-fetching two more fields than before). The product catalogue has five genuinely different consumers — a list view, a detail view, an order summary, search, and recommendations — each wanting a different subset of fields. Multiplying this cost by five demanding, frequently-changing readers is exactly why a fixed REST response shape does not scale for products, and exactly why `?fields=` or `?expand=` were deliberately not built here: they would only move the same multiplication into ad-hoc query-string parsing instead of solving it.

## Current Features

The Main Service currently supports:

- Retrieving all products
- Retrieving an individual product by ID
- Creating products
- Replacing complete products
- Partially updating products
- Deleting products
- Returning appropriate HTTP status codes
- Generating product IDs in PostgreSQL
- Persistent product storage
- Local and VM deployment environments
- API testing through Bruno
- Database inspection through SQLTools

## Product Data Model

A product currently contains:

```text
id        Database-generated product identifier
name      Product name
price     Product price
category  Product category
inStock   Product availability
```

Example product:

```json
{
  "id": 1,
  "name": "Canned unicorn meat",
  "price": 49.99,
  "category": "mythical",
  "inStock": true
}
```

## API Endpoints

### Welcome endpoint

```http
GET /
```

### Retrieve all products

```http
GET /products
```

Successful response:

```text
200 OK
```

### Retrieve a product by ID

```http
GET /products/{id}
```

Possible responses:

```text
200 OK
404 Not Found
```

### Create a product

```http
POST /products
```

Example request body:

```json
{
  "name": "Artisanal Finnish sauna air",
  "price": 24.99,
  "category": "atmospheric",
  "inStock": true
}
```

Successful response:

```text
201 Created
```

PostgreSQL automatically generates the product ID.

### Replace a product

```http
PUT /products/{id}
```

PUT replaces the complete product representation.

### Partially update a product

```http
PATCH /products/{id}
```

PATCH updates only the fields included in the request body.

Example request body:

```json
{
  "price": 19.99
}
```

### Delete a product

```http
DELETE /products/{id}
```

Successful response:

```text
204 No Content
```

## Technologies

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- Hibernate
- PostgreSQL
- Gradle
- Docker Compose
- Bruno API Client
- SQLTools
- Visual Studio Code

## Running the Main Service

The PostgreSQL database must be running before the Main Service starts.

### 1. Start PostgreSQL

From the repository root:

```bash
cd docker
docker compose up -d
```

Confirm that the database is running:

```bash
docker compose ps
```

The `webshop-db` container should have the status `Up`.

### 2. Start the Main Service

Navigate to the service directory:

```bash
cd ../main-service
```

Give the Gradle wrapper executable permission if necessary:

```bash
chmod +x gradlew
```

Start the application:

```bash
./gradlew bootRun
```

The service will be available at:

```text
http://localhost:8080
```

### 3. Stop the Main Service

Press:

```text
Ctrl + C
```

Stopping Spring Boot does not delete the products because the data is stored in PostgreSQL.

## Testing

The API can be tested using the Bruno collection stored in the repository-level `bruno/` directory.

The collection supports two environments:

```text
local   Local development environment
server  Course VM environment
```

Requests use:

```text
{{baseUrl}}/products
```

Select the appropriate Bruno environment before sending requests.

## Database Persistence

PostgreSQL data is stored in a Docker named volume.

The following command stops the container while keeping the data:

```bash
docker compose stop
```

The following command removes the container but preserves the named volume:

```bash
docker compose down
```

Do not use the following command unless all stored data should be deleted:

```bash
docker compose down -v
```

The `-v` option removes the named volume and permanently deletes the database data.

## Current Status

The Main Service has a working PostgreSQL-backed product API. All product operations have been tested locally and against the deployed course VM.

Product data remains available after restarting the Spring Boot application, confirming that the service uses persistent database storage instead of application memory.

## Planned Development

Future development will include:

- Additional webshop resources
- Product validation
- Improved error handling
- Database relationships
- Separation of product functionality into an independent service
- API gateway integration
- Authentication and authorization
- GraphQL support
- Resilience and fault-tolerance patterns
