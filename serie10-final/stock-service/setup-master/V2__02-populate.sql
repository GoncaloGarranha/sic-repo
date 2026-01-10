BEGIN;

-- ============================================================================
-- Stock Service Population
-- Stores and Products come from HQ via subscription (do NOT populate here)
-- Only populate inventory and stock movements
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS citext;

-- === INVENTORY ==============================================================
-- Populate inventory only after stores/products arrive via subscription
-- This insert will fail if HQ hasn't replicated stores/products yet
INSERT INTO retail.inventory (store_id, product_id, qty_on_hand, safety_stock)
SELECT s.store_id, p.product_id, 100, 10
FROM retail.stores s
CROSS JOIN retail.products p
ON CONFLICT (store_id, product_id) DO NOTHING;

-- === STOCK MOVEMENTS ========================================================
-- Sample stock movements (sales)
WITH cte AS (
  SELECT
    p.*, 
    row_number() OVER (ORDER BY p.product_id) AS rn,
    count(*) OVER (PARTITION BY 1) AS total,
    (random()*10+1)::integer AS quantity
  FROM retail.products p
), rn AS (
  SELECT *
  FROM cte
  WHERE rn BETWEEN total * 0.2 AND total * 0.9
  ORDER BY random()
)
INSERT INTO retail.stock_movements (store_id, product_id, qty_delta, reason, created_at)
SELECT s.store_id, rn.product_id, -rn.quantity, 'SALE', now() 
FROM retail.stores s 
CROSS JOIN rn;

COMMIT;