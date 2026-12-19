#!/usr/bin/env sh
# Creates the demo database and its two logins in the shared pg_db_local container.
# Safe to run again. Passwords default to the local-dev values the backend expects;
# override with ERP_DB_APP_PASSWORD / ERP_DB_AI_PASSWORD.
set -e
cd "$(dirname "$0")"

APP_PASSWORD="${ERP_DB_APP_PASSWORD:-mythic_app_dev}"
AI_PASSWORD="${ERP_DB_AI_PASSWORD:-mythic_ai_readonly_dev}"
CONTAINER="${PG_CONTAINER:-pg_db_local}"

docker exec -i "$CONTAINER" psql -U postgres -d postgres -v ON_ERROR_STOP=1 \
  -v app_password="'$APP_PASSWORD'" -v ai_password="'$AI_PASSWORD'" < setup.sql

echo "Database erp_qwen_computer_parts_shop_demo is ready."
