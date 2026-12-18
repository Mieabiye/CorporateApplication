CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    CONSTRAINT chk_users_role
    CHECK (role IN ('ADMIN', 'CLERK'))
);

INSERT INTO users (username, password_hash, role)
VALUES
(
    'admin',
    '$2a$12$DyGwqUOgymdHDcHxavvE8ucJs2jmUO7I4vIQ4P6w0CiTua1x.yhq6',
    'ADMIN'
),
(
    'clerk',
    '$2a$12$KjpwvhNzycHgrmrK.fiWy.sU8tfDNx7J8gOnr2atcApE0UwLv1LTm',
    'CLERK'
);