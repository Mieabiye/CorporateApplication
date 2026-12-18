-- Add loyalty points if the column does not already exist
ALTER TABLE customers
ADD COLUMN IF NOT EXISTS loyalty_points INTEGER NOT NULL DEFAULT 0;

-- Create the index concurrently if it does not already exist
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_customers_loyalty
ON customers(loyalty_points);