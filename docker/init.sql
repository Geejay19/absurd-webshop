-- Webshop database initialisation
-- Runs once, the first time the database container is created.
-- Schema is managed by Spring Data JPA for now, so nothing is required here yet.

-- Test database
CREATE DATABASE webshop_test;
GRANT ALL PRIVILEGES ON DATABASE webshop_test TO webshop_user;

-- Lesson 11: the catalogue moved to its own service with its own database.
-- This is a SEPARATE database on the same Postgres server, not a schema
-- shared with "webshop" — main-service has no access to it, and nothing
-- joins across the two. Same rule for its test database.
CREATE DATABASE productdb;
GRANT ALL PRIVILEGES ON DATABASE productdb TO webshop_user;

CREATE DATABASE productdb_test;
GRANT ALL PRIVILEGES ON DATABASE productdb_test TO webshop_user;

