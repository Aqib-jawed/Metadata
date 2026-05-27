-- V4__create_app_users.sql
-- Application user accounts; passwords are BCrypt-hashed.

CREATE TABLE app_users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username      VARCHAR(100) UNIQUE NOT NULL,
    email         VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20) NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP NOT NULL DEFAULT now()
);

COMMENT ON TABLE app_users IS 'Application users with BCrypt-hashed passwords and role-based access.';
COMMENT ON COLUMN app_users.role IS 'Either ADMIN or USER.';
