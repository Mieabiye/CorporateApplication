CREATE TABLE customers (
    id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE
    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT customers_pkey PRIMARY KEY (id),
    CONSTRAINT customers_email_unique UNIQUE (email)

);

CREATE TABLE dao_customers (
    id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,

    CONSTRAINT dao_customers_pkey PRIMARY KEY (id),
    CONSTRAINT dao_customers_email_unique UNIQUE (email)
);