CREATE TABLE orders (
    id UUID NOT NULL,
    customer_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    version INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT orders_pkey PRIMARY KEY (id),

    CONSTRAINT fk_orders_customer_id__id
    FOREIGN KEY (customer_id)
    REFERENCES customers(id)
    ON UPDATE RESTRICT
    ON DELETE CASCADE
);

CREATE TABLE order_items (
    id UUID NOT NULL,
    order_id UUID NOT NULL,
    product_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,

    CONSTRAINT order_items_pkey PRIMARY KEY (id),

    CONSTRAINT fk_order_items_order_id__id
    FOREIGN KEY (order_id)
    REFERENCES orders(id)
    ON UPDATE RESTRICT
    ON DELETE CASCADE,

    CONSTRAINT fk_order_items_product_id__id
    FOREIGN KEY (product_id)
    REFERENCES products(id)
    ON UPDATE RESTRICT
    ON DELETE RESTRICT,

    CONSTRAINT chk_order_items_quantity_positive
    CHECK (quantity > 0)
);