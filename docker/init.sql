-- Webshop database initialisation
-- Runs once, the first time the database container is created.
-- Schema is managed by Spring Data JPA for now, so nothing is required here yet.

-- Test database
CREATE DATABASE webshop_test;
GRANT ALL PRIVILEGES ON DATABASE webshop_test TO webshop_user;

