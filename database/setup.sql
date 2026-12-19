-- One-time setup of the Mythic Chipworks ERP demo database inside the shared
-- Postgres container. Run as the postgres superuser, e.g.:
--
--   docker exec -i pg_db_local psql -U postgres -v ON_ERROR_STOP=1 \
--     -v app_password="'...'" -v ai_password="'...'" < database/setup.sql
--
-- (or just run database/setup.sh, which does this with the dev defaults)
--
-- Tables themselves are created later by Flyway, running as the app login.

-- Logins ---------------------------------------------------------------------

SELECT 'CREATE ROLE erp_qwen_computer_parts_shop_app LOGIN'
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'erp_qwen_computer_parts_shop_app')
\gexec
ALTER ROLE erp_qwen_computer_parts_shop_app WITH LOGIN PASSWORD :app_password;

SELECT 'CREATE ROLE erp_qwen_computer_parts_shop_ai_readonly LOGIN'
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'erp_qwen_computer_parts_shop_ai_readonly')
\gexec
ALTER ROLE erp_qwen_computer_parts_shop_ai_readonly WITH LOGIN PASSWORD :ai_password;

-- Database (owned by the app login, so it also owns the public schema) -------

SELECT 'CREATE DATABASE erp_qwen_computer_parts_shop_demo OWNER erp_qwen_computer_parts_shop_app ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'erp_qwen_computer_parts_shop_demo')
\gexec

-- Only our two logins may connect: isolated from the other projects.
REVOKE ALL ON DATABASE erp_qwen_computer_parts_shop_demo FROM PUBLIC;
GRANT CONNECT, TEMPORARY ON DATABASE erp_qwen_computer_parts_shop_demo TO erp_qwen_computer_parts_shop_app;
GRANT CONNECT ON DATABASE erp_qwen_computer_parts_shop_demo TO erp_qwen_computer_parts_shop_ai_readonly;

-- The AI login can never write, even if a grant is added by mistake later,
-- and runaway queries are cut off.
ALTER ROLE erp_qwen_computer_parts_shop_ai_readonly SET default_transaction_read_only = on;
ALTER ROLE erp_qwen_computer_parts_shop_ai_readonly SET statement_timeout = '5s';

\connect erp_qwen_computer_parts_shop_demo

ALTER SCHEMA public OWNER TO erp_qwen_computer_parts_shop_app;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;

-- Read access for the AI to the business tables in "public" only. Tables the
-- app creates later (via Flyway) get SELECT for the AI automatically.
-- Login data lives in a separate "auth" schema that the AI cannot see.
GRANT USAGE ON SCHEMA public TO erp_qwen_computer_parts_shop_ai_readonly;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO erp_qwen_computer_parts_shop_ai_readonly;
ALTER DEFAULT PRIVILEGES FOR ROLE erp_qwen_computer_parts_shop_app IN SCHEMA public
    GRANT SELECT ON TABLES TO erp_qwen_computer_parts_shop_ai_readonly;
