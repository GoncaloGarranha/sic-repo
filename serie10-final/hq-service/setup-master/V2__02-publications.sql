/*
MIT License
Copyright (c) 2025, Nuno Datia, ISEL
*/

--------------------------------------------------------------------------------
--- PUBLICATIONS - Safe for Flyway (Local operations)
--------------------------------------------------------------------------------

-- Publish stores to all services
DROP PUBLICATION IF EXISTS pub_store_metadata;
CREATE PUBLICATION pub_store_metadata FOR TABLE hq.store;

-- Publish products to stores and stock
DROP PUBLICATION IF EXISTS pub_product_to_store;
CREATE PUBLICATION pub_product_to_store FOR TABLE hq.product;

-- Separate publications for sales-service
DROP PUBLICATION IF EXISTS pub_store_to_sales;
CREATE PUBLICATION pub_store_to_sales FOR TABLE hq.store;

DROP PUBLICATION IF EXISTS pub_product_to_sales;
CREATE PUBLICATION pub_product_to_sales FOR TABLE hq.product;

-- Grant permissions to replication users
GRANT SELECT ON ALL TABLES IN SCHEMA hq TO hq_pub;
GRANT USAGE ON SCHEMA store TO rep_user;
GRANT SELECT ON ALL TABLES IN SCHEMA store TO rep_user;
GRANT USAGE ON SCHEMA shared TO rep_user;
GRANT SELECT ON ALL TABLES IN SCHEMA shared TO rep_user;
