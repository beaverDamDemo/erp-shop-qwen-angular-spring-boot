-- Login data lives in its own schema, which the AI's read-only login cannot see.
CREATE TABLE auth.app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('MANAGER', 'SALES')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
