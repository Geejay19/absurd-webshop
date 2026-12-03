# Absurd Webshop

A service-based online webshop developed as part of the **Service-Based Software Development** course. The project uses a deliberately unusual product catalogue so that the main focus remains on service architecture, API development, communication between services, and system resilience.

## Project Overview

The goal of this project is to build an online webshop using a service-based architecture.

The webshop sells fictional products such as canned unicorn meat, artisanal air from a Finnish sauna, certificates of cloud ownership, and bottled silence.

As the project progresses, the system will include:

- Independent backend services
- Separate service databases
- An API gateway
- A GraphQL API
- Resilience and fault-tolerance patterns
- Local and server deployment environments

## Current Status

`main-service` now has:

- Product and category CRUD with DTOs and bean validation
- Error handling via `GlobalExceptionHandler` and API docs via Swagger UI
- JWT authentication and registration/login, with role-based access control
- Orders: customers place and list their own orders, with `OrderLine` → `Product` relationships
- Order status (`PENDING`/`PAID`/`SHIPPED`/`CANCELLED`) and `GET /api/v1/orders?status=&since=` filtering
- A PostgreSQL-backed MockMvc integration test suite
- A Bruno collection covering all of the above, against both local and VM environments

See `main-service/src/main/java/sbsd/webshop/main_service/README.md` for the week-by-week detail.

## Technologies and Tools

- Java
- Spring Boot
- Spring Web
- Gradle
- Bruno API Client
- Visual Studio Code
- Git and GitLab
- Ubuntu / Windows Subsystem for Linux

## Repository Structure

```text
service-based-development/
├── bruno/                  # Saved Bruno API collection and requests
├── main-service/           # Current Spring Boot service
│   ├── gradle/             # Gradle wrapper files
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/       # Application source code
│   │   │   └── resources/  # Application configuration and resources
│   │   └── test/           # Automated tests
│   ├── build.gradle.kts    # Gradle build configuration
│   ├── gradlew             # Gradle wrapper for Linux and macOS
│   ├── gradlew.bat         # Gradle wrapper for Windows
│   └── settings.gradle.kts
└── product-service/        # Reserved for a service added later in the course
```

## Prerequisites

Before running the project, ensure that a compatible Java Development Kit is installed.

Check the installed Java version:

```bash
java --version
```

A separate Gradle installation is not required because the project includes the Gradle wrapper.

## Running the Application

Navigate to the main service directory:

```bash
cd main-service
```

On Ubuntu, Linux, or macOS, give the Gradle wrapper executable permission if required:

```bash
chmod +x gradlew
```

Start the application:

```bash
./gradlew bootRun
```

On Windows PowerShell, use:

```powershell
.\gradlew.bat bootRun
```

The application will be available at:

```text
http://localhost:8080
```

To stop the application, press `Ctrl + C` in the terminal.

## API Endpoint

### Welcome

```http
GET /
```

Local request URL:

```text
http://localhost:8080/
```

Example response:

```text
Welcome to the Absurd Webshop — where the unicorn meat is canned fresh daily.
```

A successful request returns:

```text
200 OK
```

## API Testing

The `bruno/` directory contains the Bruno collection used to test the API.

To test the welcome endpoint:

1. Start `main-service`.
2. Open the collection in Bruno.
3. Select the `Welcome` request.
4. Send the request.
5. Confirm that the response status is `200 OK`.

## Lesson 12: Running on the Cloud (EC2 + RDS)

The three services (`gateway` on 8080, `product-service` on 8081, `main-service` on 8082) run on one EC2 instance. Their data lives in one Amazon RDS PostgreSQL instance with two databases: `productdb` (product-service) and `maindb` (main-service). Compute can be replaced at any time; the data survives restarts because it is in RDS, not in the app.

### Configuration comes from the environment

The datasource and secrets are not hardcoded. Each property reads an environment variable and falls back to a local-development default (the docker Postgres in `docker/`):

| Variable | Used by | Purpose |
|----------|---------|---------|
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | product-service, main-service | database connection |
| `CATALOGUE_GRAPHQL_URL` | main-service | internal address of the product service |
| `JWT_SECRET` | main-service | JWT signing key |
| `SEED_ADMIN_PASSWORD` | main-service | seeded admin password |
| `CATALOGUE_ADMIN_PASSWORD` | product-service | catalogue admin password |

No real password is committed. The defaults only work against the local docker database.

### Network boundaries

- EC2 security group: port 22 from my IP, port 8080 from anywhere. Ports 8081 and 8082 stay closed.
- RDS security group: port 5432 from the EC2 security group only. RDS is not publicly accessible.

### Deploy

```bash
# on the EC2 box, from the repo root
./gradlew :gateway:bootJar :product-service:bootJar :main-service:bootJar

export RDS_ENDPOINT=<endpoint>.rds.amazonaws.com
export DB_PASSWORD='<rds master password>'
export JWT_SECRET='<random string, at least 32 characters>'
export SEED_ADMIN_PASSWORD='<main-service admin password>'
export CATALOGUE_ADMIN_PASSWORD='<product-service admin password>'
./start.sh
```

Create the two databases once from the box: `CREATE DATABASE productdb;` and `CREATE DATABASE maindb;`.

### Health checks

On the box, `curl -s localhost:8081/actuator/health` (product), `localhost:8082/actuator/health` (main) and `localhost:8080/actuator/health` (gateway). Product and main include a database check. The gateway health is also reachable from outside on port 8080.

### Bruno

Use the `cloud` environment in `bruno/sbsd-web-shop-ubuntu/environments/`: replace `REPLACE-WITH-EC2-PUBLIC-DNS` with the instance's public DNS (it changes each time the lab starts). Requests through the gateway on 8080 should pass; direct requests to 8081 should fail from outside.

## Next Steps

The project will be developed incrementally according to the course instructions. Upcoming work includes:

- A GraphQL API for the product catalogue
- Splitting products into their own service with its own database
- Adding an API gateway in front of both services
- Implementing resilience patterns