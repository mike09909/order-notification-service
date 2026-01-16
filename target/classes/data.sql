-- Initialize default users for authentication
-- Password: password (BCrypt encoded)

INSERT INTO users (username, password, role, created_at)
VALUES ('admin', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'ADMIN', CURRENT_TIMESTAMP);

INSERT INTO users (username, password, role, created_at)
VALUES ('user', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'USER', CURRENT_TIMESTAMP);

-- Note: The default password for both users is 'password'
-- In production, use secure passwords and consider using environment variables
