-- Database creation
CREATE DATABASE IF NOT EXISTS db_01 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_01;

-- Table structures (matching Hibernate entity mappings)
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS employees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS employee_roles (
    employee_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (employee_id, role_id),
    FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_value VARCHAR(1000) NOT NULL UNIQUE,
    token_type VARCHAR(255) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    expired BOOLEAN NOT NULL DEFAULT FALSE,
    employee_id BIGINT NOT NULL,
    FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

-- Seed initial data
-- Password for admin: admin123 (BCrypt hash)
-- Password for employee1: employee123 (BCrypt hash)
INSERT IGNORE INTO roles (id, name) VALUES (1, 'ROLE_HR');
INSERT IGNORE INTO roles (id, name) VALUES (2, 'ROLE_EMPLOYEE');

INSERT IGNORE INTO employees (id, username, password, active) VALUES 
(1, 'admin', '$2a$10$n2gXzlyb33j.rA.y/Xf7LulG8.nJpLhIvhJ2WcO4.YwJc6g0L4cIe', TRUE),
(2, 'employee1', '$2a$10$f66/e3hX9g73n6s.K8XFpOxu0p32zVw6d1fQ.X2x3n/C5g1jR8h2e', TRUE);

INSERT IGNORE INTO employee_roles (employee_id, role_id) VALUES (1, 1);
INSERT IGNORE INTO employee_roles (employee_id, role_id) VALUES (2, 2);
