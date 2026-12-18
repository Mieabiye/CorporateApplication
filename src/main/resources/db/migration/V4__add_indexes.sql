-- Index for retrieving orders by customer
CREATE INDEX idx_orders_customer_id
ON orders(customer_id);

-- Index for filtering orders by status
CREATE INDEX idx_orders_status
ON orders(status);

-- Partial index for pending orders
CREATE INDEX idx_orders_pending_created_at
ON orders(created_at)
WHERE status = 'PENDING';

-- GIN index for searching product JSONB attributes
CREATE INDEX idx_products_attributes
ON products USING GIN(attributes);