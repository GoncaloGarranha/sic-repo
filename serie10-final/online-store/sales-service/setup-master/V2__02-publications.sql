/*
MIT License
Copyright (c) 2025, Nuno Datia, ISEL
*/

--------------------------------------------------------------------------------
--- PUBLICATIONS - Local Operation (Safe for Flyway)
--- Publishes local data to HQ
--------------------------------------------------------------------------------

-- Publish customer profiles to HQ
DROP PUBLICATION IF EXISTS pub_customers_to_hq;
CREATE PUBLICATION pub_customers_to_hq FOR TABLE shared.customer_profile;

-- Publish online sales to HQ
DROP PUBLICATION IF EXISTS pub_sales_online;
CREATE PUBLICATION pub_sales_online FOR TABLE store.sales;

-- Publish online sale items to HQ
DROP PUBLICATION IF EXISTS pub_sale_item_online;
CREATE PUBLICATION pub_sale_item_online FOR TABLE store.sale_item;

-- Grant SELECT permissions to replication user
GRANT SELECT ON shared.customer_profile TO store_online_sub;
GRANT SELECT ON store.sales TO store_online_sub;
GRANT SELECT ON store.sale_item TO store_online_sub;