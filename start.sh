#!/usr/bin/env bash
# Start the three services on ONE box (the EC2 instance). Config is supplied
# from the environment at runtime - nothing secret is committed to git.
#
# On the box, from the repo root, after building:
#   ./gradlew :gateway:bootJar :product-service:bootJar :main-service:bootJar
#   export RDS_ENDPOINT=<your-endpoint>.rds.amazonaws.com
#   export DB_PASSWORD='<rds master password>'
#   export JWT_SECRET='<random string of at least 32 characters>'
#   export SEED_ADMIN_PASSWORD='<main-service admin password>'
#   export CATALOGUE_ADMIN_PASSWORD='<product-service admin password>'
#   ./start.sh
#
# Logs go to *.log in the current directory. Stop with: pkill -f 'java -jar'
set -euo pipefail

: "${RDS_ENDPOINT:?set RDS_ENDPOINT to your RDS endpoint}"
: "${DB_PASSWORD:?set DB_PASSWORD to the RDS master password}"
: "${JWT_SECRET:?set JWT_SECRET (at least 32 characters)}"
: "${SEED_ADMIN_PASSWORD:?set SEED_ADMIN_PASSWORD}"
: "${CATALOGUE_ADMIN_PASSWORD:?set CATALOGUE_ADMIN_PASSWORD}"
DB_USER="${DB_USER:-webshop}"

jar() { ls "$1"/build/libs/*.jar | grep -v plain | head -1; }

echo "Starting product-service (8081) -> productdb ..."
SPRING_DATASOURCE_URL="jdbc:postgresql://${RDS_ENDPOINT}:5432/productdb" \
SPRING_DATASOURCE_USERNAME="$DB_USER" \
SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD" \
CATALOGUE_ADMIN_PASSWORD="$CATALOGUE_ADMIN_PASSWORD" \
  nohup java -jar "$(jar product-service)" > product.log 2>&1 &

echo "Starting main-service (8082) -> maindb ..."
SPRING_DATASOURCE_URL="jdbc:postgresql://${RDS_ENDPOINT}:5432/maindb" \
SPRING_DATASOURCE_USERNAME="$DB_USER" \
SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD" \
CATALOGUE_GRAPHQL_URL="http://localhost:8081/graphql" \
JWT_SECRET="$JWT_SECRET" \
SEED_ADMIN_PASSWORD="$SEED_ADMIN_PASSWORD" \
  nohup java -jar "$(jar main-service)" > main.log 2>&1 &

echo "Starting gateway (8080, public) ..."
nohup java -jar "$(jar gateway)" > gateway.log 2>&1 &

echo "All launched. Watch with: tail -f *.log"
echo "Health (on the box): curl -s localhost:8081/actuator/health"
