-- Laboratory 3: Analytical queries for the order-management system
-- Run these queries against the corporate_dev database.

-- Query 1: Total revenue per customer.
SELECT
    c.id AS customer_id,
    c.name AS customer_name,
    c.email,
    SUM(oi.quantity * oi.unit_price) AS total_revenue
FROM customers c
INNER JOIN orders o
    ON c.id = o.customer_id
INNER JOIN order_items oi
    ON o.id = oi.order_id
GROUP BY
    c.id,
    c.name,
    c.email
ORDER BY total_revenue DESC;


-- Query 2: Top 3 best-selling products by quantity sold.
SELECT
    p.id AS product_id,
    p.name AS product_name,
    SUM(oi.quantity) AS total_quantity_sold
FROM products p
INNER JOIN order_items oi
    ON p.id = oi.product_id
GROUP BY
    p.id,
    p.name
ORDER BY total_quantity_sold DESC
LIMIT 3;


-- Query 3: Customers who have not placed an order in the last 30 days.
SELECT
    c.id,
    c.name,
    c.email
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM orders o
    WHERE o.customer_id = c.id
      AND o.created_at >= CURRENT_TIMESTAMP - INTERVAL '30 days'
)
ORDER BY c.name;


-- Query 4: Products whose JSONB attributes contain color = black.
SELECT
    id,
    name,
    price,
    attributes
FROM products
WHERE attributes @> '{"color":"black"}'::jsonb
ORDER BY name;


-- Query 5: Monthly revenue compared with the previous month using LAG().
WITH monthly_revenue AS (
    SELECT
        DATE_TRUNC('month', o.created_at)::date AS revenue_month,
        SUM(oi.quantity * oi.unit_price) AS total_revenue
    FROM orders o
    INNER JOIN order_items oi
        ON o.id = oi.order_id
    GROUP BY DATE_TRUNC('month', o.created_at)
),
revenue_comparison AS (
    SELECT
        revenue_month,
        total_revenue,
        LAG(total_revenue) OVER (
            ORDER BY revenue_month
        ) AS previous_month_revenue
    FROM monthly_revenue
)
SELECT
    revenue_month,
    total_revenue,
    previous_month_revenue,
    total_revenue - previous_month_revenue AS revenue_change
FROM revenue_comparison
ORDER BY revenue_month;
