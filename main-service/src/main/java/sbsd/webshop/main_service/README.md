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

### Week 4: DTOs and Validation

Products and categories were refactored to use request/response DTOs instead of exposing the entity directly, and bean validation was added.

Features added:

- Added `CreateProductRequest`, `UpdateProductRequest`, `ProductResponse` DTOs
- Added `ProductMapper` to convert between `Product` and the DTOs
- Added `CreateCategoryRequest`, `UpdateCategoryRequest`, `CategoryResponse` DTOs and `CategoryMapper`
- Added bean validation annotations on the request DTOs (blank name, negative price, oversized SKU, missing category)
- Rearranged `ProductController` and `CategoryController` to use the new DTOs instead of the entity
- Added Bruno validation requests for the new rejection cases

### Week 5: Error Handling and API Documentation

The service got consistent error responses and generated API documentation.

Features added:

- Added `GlobalExceptionHandler` using Spring's `ProblemDetail` for consistent error responses
- Added `ProductNotFoundException`
- Added `springdoc-openapi-starter-webmvc-ui` (Swagger UI at `/swagger-ui.html`)
- Updated Bruno requests to match the new error response format

### Week 6: Authentication

JWT-based authentication and role-based access control were added.

Features added:

- Added `User` entity, `Role` enum (`USER`, `ADMIN`), `UserRepository`
- Added `JwtService`, `JwtAuthFilter`, `CustomUserDetailsService`
- Added `AuthController` with `POST /api/v1/auth/register` and `/login`
- Added `SecurityConfig`: anonymous reads, `ADMIN`-only writes on products/categories, authenticated-only orders
- Seeded an admin user on startup (`AdminSeeder`)
- Added `ShopOrder`, `OrderController`, `OrderRepository` so a customer can place and read their own orders
- Added the Bruno `Auth` folder and rejection requests for anonymous/wrong-role/malformed-token cases

### Week 7: JPA Relationships and Integration Tests

Orders moved from a flat `ShopOrder` to a proper entity graph, and products gained a database-backed category relationship.

Features added:

- Replaced `ShopOrder` with `Order` + `OrderLine` (`@OneToMany`), each line pointing at a `Product`
- Added `Product` → `Category` (`@ManyToOne`) relationship, with `categoryId` in the product DTOs
- Added `CategorySeeder` to seed categories on startup
- Split product DTOs further: added `PatchProductRequest` and `PATCH /api/v1/products/{id}`
- Added `GlobalExceptionHandler` handlers for `DataIntegrityViolationException` (409, e.g. duplicate SKU/username) and `EntityNotFoundException` (404)
- Added a separate `webshop_test` database and `application-test.properties` (`ddl-auto=create-drop`) for isolated test runs
- Added `ApiIntegrationTest` base class plus `OrderEndpointTest`, `ProductEndpointTest`, `UserEndpointTest`, `SmokeTest` (MockMvc integration tests)
- Updated the Bruno collection: `categoryId` in product requests, `lines[]` in order requests, `List own orders`, `Patch product`

### Week 8: Order Status and Query-Parameter Filtering

Orders were given a status, and the order list endpoint was extended with optional, combinable query-parameter filters.

Features added:

- Added `OrderStatus` enum (`PENDING`, `PAID`, `SHIPPED`, `CANCELLED`) in the `order` package
- Added `status` to `Order`, mapped with `@Enumerated(EnumType.STRING)` — storing the name instead of `ORDINAL` keeps the database immune to the enum being reordered later
- Added `createdAt` to `Order`, populated with `@CreationTimestamp`
- New orders default to `PENDING`, assigned in `OrderService.create` — `CreateOrderRequest` has no `status` field
- Replaced the single `findByUsername` query with one JPQL query, `OrderRepository.findFiltered`, using the `(:param IS NULL OR column = :param)` pattern so both filters are optional and combinable without a method per combination
- `status` is compared as a cast `String` and `since` as a cast `timestamp` in the query, because PostgreSQL can't infer a type for a bind parameter that only appears in an `IS NULL` check
- `OrderController.list` binds `status` as `OrderStatus` (so `?status=BANANA` returns `400`) and `since` as `Instant`, both `@RequestParam(required = false)`
- Results ordered newest first (`ORDER BY createdAt DESC`)
- Updated `OrderEndpointTest` and the Bruno `Orders` collection for the new field and the new filter requests

Endpoint changed:

```http
GET /api/v1/orders
GET /api/v1/orders?status=PENDING
GET /api/v1/orders?since=2025-09-01T00:00:00Z
GET /api/v1/orders?status=PAID&since=2025-09-01T00:00:00Z
```

#### Counting exercise: what one field touched

Places the single new `status` field touched:

1. `OrderStatus` — new enum type
2. `Order` — new `status` column, new `createdAt` column
3. `OrderResponse` — new record components and the `from(Order)` mapping
4. `OrderService.create` — assigning the `PENDING` default
5. `OrderRepository` — `findByUsername` replaced by `findFiltered`
6. `OrderController` — `findAll` replaced by `list`, now taking two `@RequestParam`s
7. Local and VM databases — `orders` needed a `docker compose down -v && up -d` rebuild
8. `OrderEndpointTest` — existing assertions plus new tests for the filters and the `400`
9. Bruno `Orders` requests — existing ones gained a `status` assertion, three new ones added
10. Every existing consumer of `GET /api/v1/orders` and `/{id}` — now gets `status` and `createdAt` whether it asked for them or not

One field, one service, effectively one consumer, and it still touched ten places. The product catalogue has at least five different consumers wanting different subsets of its fields, which is why a fixed REST shape doesn't scale for it, and why `?fields=`/`?expand=` weren't built here instead.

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

The Main Service has a working PostgreSQL-backed product, category, and order API, with JWT authentication, validation, error handling, and order status filtering. All of it has been tested locally and against the deployed course VM.

Data remains available after restarting the Spring Boot application, confirming the service uses persistent database storage instead of application memory.

## Planned Development

Future development will include:

- A GraphQL API for the product catalogue
- Separation of product functionality into an independent service with its own database
- API gateway in front of both services
- Resilience and fault-tolerance patterns
