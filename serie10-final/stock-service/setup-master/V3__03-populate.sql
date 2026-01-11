BEGIN;

-- ============================================================================
-- Stock Service Population
-- Stores and Products come from HQ via subscription (do NOT populate here)
-- Only populate inventory
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS citext;

-- === INVENTORY ==============================================================
-- Populate inventory only after stores/products arrive via subscription
-- This insert will fail if HQ hasn't replicated stores/products yet
INSERT INTO retail.inventory (store_id, product_id, qty_on_hand, safety_stock)
SELECT s.store_id, p.product_id, 100, 10
FROM hq.store s
CROSS JOIN hq.product p
ON CONFLICT (store_id, product_id) DO NOTHING;

COMMIT;