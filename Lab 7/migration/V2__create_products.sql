CREATE TABLE products (
    id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    attributes JSONB NOT NULL DEFAULT '{}'::jsonb,

    CONSTRAINT products_pkey PRIMARY KEY (id)
);