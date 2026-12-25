# Absurd Webshop

A webshop backend built as three Spring Boot services behind an API gateway. It sells canned unicorn meat, artisanal air from a Finnish sauna and bottled silence: the products are absurd so that the focus stays on the architecture.

Built as a course project for Service-Based Software Development (5G00GC13) at TAMK.

## Highlights

- **Service split with separate databases.** The catalogue and the orders are owned by different services, and neither reads the other's database.
- **API gateway.** Spring Cloud Gateway gives clients a single public port and routes each request to the right service.
- **REST and GraphQL.** Products and categories have a REST API and a GraphQL API with filtering and mutations. Order history is also available through GraphQL.
- **Service-to-service calls.** When an order is placed, the main service asks the product service for the current price and stock. Prices sent by the client are never trusted.
- **Security.** JWT authentication with BCrypt password hashing and role-based access for customers and administrators.
- **Configuration from the environment.** Database credentials and secrets for deployment are read from environment variables.
- **Testing.** Integration tests with MockMvc and PostgreSQL, plus a Bruno collection for the API.

## Contents

- [Architecture](#architecture)
- [How it works](#how-it-works)
- [Data model](#data-model)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Code guide](#code-guide)
- [Run it locally](#run-it-locally)
- [API overview](#api-overview)
- [Tests](#tests)
- [Deployment](#deployment)
- [Current limitations](#current-limitations)

## Architecture

```mermaid
flowchart LR
    client([Client]) --> gateway["gateway :8080"]
    gateway -- "/catalog/**" --> product["product-service :8081"]
    gateway -- "all other paths" --> main["main-service :8082"]
    main -- "GraphQL: price and stock" --> product
    product --> productdb[("productdb")]
    main --> maindb[("orders and users database")]
```

| Service | Responsibility | Data it owns |
|---------|----------------|--------------|
| `gateway` | Public entry point and routing | None |
| `product-service` | Product catalogue and stock | Products, categories |
| `main-service` | Registration, login and orders | Users, orders, order lines |

The gateway removes the `/catalog` prefix before forwarding, so `/catalog/graphql` reaches the product service as `/graphql`. The main service calls the product service directly, not through the gateway.

### Layers inside a service

```mermaid
flowchart TD
    request([HTTP request]) --> security["Security filter chain"]
    security --> controller["REST and GraphQL controllers"]
    controller --> service["Services: business rules"]
    service --> repository["Spring Data repositories"]
    repository --> database[("PostgreSQL")]
    controller -. "errors" .-> handler["Exception handlers"]
```

## How it works

### Logging in

```mermaid
sequenceDiagram
    actor C as Customer
    participant G as gateway
    participant M as main-service
    participant DB as Database

    C->>G: POST /api/v1/auth/register
    G->>M: forward
    M->>DB: save user with hashed password
    M-->>C: 201 Created

    C->>G: POST /api/v1/auth/login
    G->>M: forward
    M->>DB: find user
    M-->>C: JWT, valid for one hour

    C->>G: GET /api/v1/orders with Bearer token
    G->>M: forward
    M->>M: verify token signature and expiry
    M->>DB: read this user's orders
    M-->>C: order list
```

### Placing an order

```mermaid
sequenceDiagram
    actor C as Customer
    participant G as gateway
    participant M as main-service
    participant P as product-service
    participant DB as Order database

    C->>G: POST /api/v1/orders (product ids and quantities)
    G->>M: forward
    loop each order line
        M->>P: GraphQL product(id): name, price, inStock
        P-->>M: product data
    end
    alt every product exists and is in stock
        M->>DB: save order with a price snapshot
        M-->>C: 201 Created
    else product not found
        M-->>C: 404 Not Found
    else out of stock
        M-->>C: 400 Bad Request
    else catalogue unreachable
        M-->>C: 503 Service Unavailable
    end
```

## Data model

Each service has its own database. An order line stores a copy of the product's name and price, so later catalogue changes do not alter old orders. `productId` is only a reference by value, not a foreign key.

**Product service**

```mermaid
erDiagram
    CATEGORY ||--o{ PRODUCT : contains
    CATEGORY {
        long id PK
        string name UK
        string description
        boolean active
    }
    PRODUCT {
        long id PK
        string name UK
        string sku UK
        string description
        decimal price
        int stock
    }
```

**Main service**

```mermaid
erDiagram
    ORDERS ||--|{ ORDER_LINES : has
    USERS {
        long id PK
        string username UK
        string password
        string role
    }
    ORDERS {
        long id PK
        string username
        string status
        datetime createdAt
    }
    ORDER_LINES {
        long id PK
        long productId
        string productName
        decimal unitPrice
        int quantity
    }
```

## Tech stack

Java 21, Spring Boot 4, Spring Cloud Gateway, Spring Security, Spring Data JPA, Spring for GraphQL, PostgreSQL, Gradle, Docker, AWS EC2 and RDS, Bruno.

## Project structure

```text
.
├── gateway/                    # API gateway
│   ├── src/main/java/sbsd/webshop/gateway/
│   ├── src/main/resources/application.yml      # routes
│   └── build.gradle.kts
├── product-service/            # Catalogue service
│   ├── src/main/java/sbsd/webshop/product_service/
│   │   ├── category/           # Categories (with dto/)
│   │   └── product/            # Products (with dto/)
│   ├── src/main/resources/
│   │   ├── graphql/schema.graphqls
│   │   ├── graphiql/index.html
│   │   └── application.properties
│   ├── src/test/               # Integration tests
│   └── build.gradle.kts
├── main-service/               # Users and orders service
│   ├── src/main/java/sbsd/webshop/main_service/
│   │   ├── auth/               # Registration, login, JWT
│   │   ├── catalogue/          # Client for the product service
│   │   ├── order/              # Orders (with dto/)
│   │   └── user/               # User entity and roles
│   ├── src/main/resources/
│   │   ├── graphql/schema.graphqls
│   │   ├── graphiql/index.html
│   │   └── application.properties
│   ├── src/test/               # Integration tests
│   └── build.gradle.kts
├── bruno/                      # API request collection
├── docker/                     # Local PostgreSQL (Compose file and init script)
├── Dockerfile                  # Container image for any one service
├── start.sh                    # Starts all three services on a server
├── settings.gradle.kts         # Declares the three Gradle modules
└── build.gradle.kts            # Shared Gradle settings
```

## Code guide

Every Java file in the project, grouped by service and package.

### gateway

**Application**

| File | What it does |
|------|--------------|
| `GatewayApplication.java` | Starts the gateway. Routing is configured in `application.yml`, not in Java. |

### product-service

**Application and shared**

| File | What it does |
|------|--------------|
| `ProductServiceApplication.java` | Starts the service. |
| `SecurityConfig.java` | Makes catalogue reads public and requires the admin, using HTTP Basic, for REST writes. |
| `GlobalExceptionHandler.java` | Turns REST errors (not found, duplicate value, invalid input) into Problem Detail responses. |

**category**

| File | What it does |
|------|--------------|
| `Category.java` | Database entity for a product category. |
| `CategoryController.java` | REST endpoints to list, read, create, update and delete categories. |
| `CategoryService.java` | Category business logic. |
| `CategoryRepository.java` | Database access for categories. |
| `CategoryMapper.java` | Converts between entities and request or response objects. |
| `CategorySeeder.java` | Adds four starting categories at startup, if they are missing. |
| `CategoryNotFoundException.java` | Thrown when a category id does not exist. |

**category/dto**

| File | What it does |
|------|--------------|
| `CreateCategoryRequest.java` | Validated input for creating a category. |
| `UpdateCategoryRequest.java` | Validated input for updating a category. |
| `CategoryResponse.java` | Category data returned to the client. |

**product**

| File | What it does |
|------|--------------|
| `Product.java` | Database entity for a product: name, SKU, price, stock and category. |
| `ProductController.java` | REST endpoints for products, including full (`PUT`) and partial (`PATCH`) updates. |
| `ProductGraphQlController.java` | GraphQL queries `products` and `product`, and the computed `inStock` field. |
| `ProductMutationController.java` | Admin-only GraphQL mutations `createProduct` and `updateProductStock`. |
| `ProductService.java` | Product business logic, including filtering by category, stock, price and name. |
| `ProductRepository.java` | Database access for products, with support for dynamic filters. |
| `ProductMapper.java` | Converts between entities and request or response objects. |
| `ProductFilter.java` | The filter options of the GraphQL `products` query. |
| `ProductNotFoundException.java` | Thrown when a product id does not exist. |
| `ProductGraphQlExceptionHandler.java` | Turns errors into GraphQL error responses. |

**product/dto**

| File | What it does |
|------|--------------|
| `CreateProductRequest.java` | Validated input for creating a product through REST. |
| `CreateProductGraphQlInput.java` | Validated input for the `createProduct` mutation. |
| `UpdateProductRequest.java` | Validated input for replacing a product. |
| `PatchProductRequest.java` | Input for a partial update. Only the fields sent are changed. |
| `ProductResponse.java` | Product data returned to the client. |

### main-service

**Application and shared**

| File | What it does |
|------|--------------|
| `MainServiceApplication.java` | Starts the service. |
| `SecurityConfig.java` | Sets which paths are public, enables JWT checks and provides the BCrypt password encoder. |
| `GlobalExceptionHandler.java` | Turns errors into Problem Detail responses, including out of stock and catalogue unavailable. |
| `WelcomeController.java` | Simple `/` and `/welcome` endpoints. |

**auth**

| File | What it does |
|------|--------------|
| `AuthController.java` | Registration and login endpoints. |
| `JwtService.java` | Creates and verifies signed JWTs. |
| `JwtAuthFilter.java` | Reads the Bearer token on each request and identifies the user. |
| `CustomUserDetailsService.java` | Loads a user from the database for Spring Security. |
| `AdminSeeder.java` | Creates the administrator account at startup, if it is missing. |
| `RegisterRequest.java` | Validated input for registration. |
| `LoginRequest.java` | Validated input for login. |
| `AuthResponse.java` | Login result: token, token type, username and role. |
| `UserResponse.java` | Registered user data, without the password. |

**user**

| File | What it does |
|------|--------------|
| `User.java` | Database entity for a user account. |
| `Role.java` | The roles `USER` and `ADMIN`. |
| `UserRepository.java` | Database access for users. |

**catalogue**

| File | What it does |
|------|--------------|
| `ProductCatalogue.java` | Interface the order logic uses to look up a product, so tests can replace the real service. |
| `CatalogueClient.java` | Implements that interface with a GraphQL call to the product service. |
| `CatalogueClientConfig.java` | Sets up the GraphQL client and the product service address. |
| `ProductNotFoundException.java` | The catalogue has no product with that id. |
| `OutOfStockException.java` | The product cannot be ordered because it has no stock. |
| `CatalogueUnavailableException.java` | The product service could not be reached. |

**order**

| File | What it does |
|------|--------------|
| `Order.java` | Database entity for an order: owner, status, creation time and lines. |
| `OrderLine.java` | One ordered product, with a snapshot of its name and price. |
| `OrderStatus.java` | `PENDING`, `PAID`, `SHIPPED`, `CANCELLED`. |
| `OrderController.java` | REST endpoints to create, list and read your own orders. |
| `OrderGraphQlController.java` | The GraphQL `myOrders` query. |
| `OrderService.java` | Order rules: checks each product, takes the price from the catalogue and keeps orders private to their owner. |
| `OrderRepository.java` | Database access, including filtering by status and date. |

**order/dto**

| File | What it does |
|------|--------------|
| `CreateOrderRequest.java` | Input for a new order: a non-empty list of lines. |
| `OrderLineRequest.java` | Product id and quantity. |
| `OrderResponse.java` | Order data returned to the client. |
| `OrderLineResponse.java` | One line of that response. |

### Tests

**product-service**

| File | What it does |
|------|--------------|
| `ApiIntegrationTest.java` | Shared setup for the integration tests. |
| `ProductServiceApplicationTests.java` | Checks that the application starts. |
| `ProductEndpointTest.java` | Product REST endpoints, access control, duplicates and invalid categories. |
| `ProductGraphQlTest.java` | GraphQL queries, filtering, mutation access and the deprecated field. |

**main-service**

| File | What it does |
|------|--------------|
| `ApiIntegrationTest.java` | Shared setup for the integration tests. |
| `MainServiceApplicationTests.java` | Checks that the application starts. |
| `SmokeTest.java` | Checks that the root endpoint responds. |
| `StubCatalogueConfig.java` | A fake product catalogue, so these tests run without the product service. |
| `UserEndpointTest.java` | Registration and login, including failure cases. |
| `OrderEndpointTest.java` | Creating, reading and filtering orders, ownership and validation. |

## Run it locally

You need Java 21 and Docker.

Start PostgreSQL:

```bash
docker compose -f docker/docker-compose.yml up -d
```

Then start each service in its own terminal, from the repository root:

```bash
./gradlew :product-service:bootRun
```

```bash
./gradlew :main-service:bootRun
```

```bash
./gradlew :gateway:bootRun
```

The default passwords in the configuration are for local development only.

## API overview

All paths below go through the gateway at `http://localhost:8080`.

| Method | Path | Access |
|--------|------|--------|
| `POST` | `/api/v1/auth/register`, `/api/v1/auth/login` | Public |
| `GET`, `POST` | `/api/v1/orders` | Logged-in user (JWT) |
| `GET` | `/api/v1/orders/{id}` | Owner of the order |
| `GET` | `/catalog/api/v1/products`, `/catalog/api/v1/categories` | Public |
| `POST`, `PUT`, `PATCH`, `DELETE` | `/catalog/api/v1/products`, `/catalog/api/v1/categories` | Catalogue admin (HTTP Basic) |
| `POST` | `/catalog/graphql` | Queries public, mutations admin |
| `POST` | `/graphql` | `myOrders`, logged-in user |

Orders can be filtered with `?status=` and `?since=`.

## Tests

The tests need the PostgreSQL container running.

```bash
./gradlew test
```

## Deployment

The services have been set up to run on an AWS EC2 instance with an Amazon RDS PostgreSQL database. Only the gateway port is meant to be public. [`start.sh`](start.sh) lists the required environment variables and starts all three services.

To build a container image for one service:

```bash
./gradlew clean bootJar
```

```bash
docker build --build-arg SERVICE=gateway -t webshop-gateway .
```

The gateway and main service currently expect the other services on `localhost`, so running the whole system as separate containers needs further configuration.

## Current limitations

- Placing an order checks that a product is in stock, but does not reduce the stock or compare it with the ordered quantity.
- New orders are `PENDING`, and there is no endpoint yet to change the status.
- There are no timeouts, retries or circuit breaker for calls between services.
- The two services have separate logins (JWT and HTTP Basic).
- There is no Docker Compose setup for the whole system.
