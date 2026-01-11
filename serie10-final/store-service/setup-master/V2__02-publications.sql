/*
MIT License
Copyright (c) 2025, Nuno Datia, ISEL
*/

--------------------------------------------------------------------------------
--- PUBLICATIONS - Store Service
--------------------------------------------------------------------------------

-- Publish customers to HQ
DROP PUBLICATION IF EXISTS pub_customers_to_hq;
CREATE PUBLICATION pub_customers_to_hq
    FOR TABLE shared.customers
    WITH (publish = 'insert, update');

-- Publish local sales to HQ
DROP PUBLICATION IF EXISTS pub_sales_to_hq;
CREATE PUBLICATION pub_sales_to_hq
    FOR TABLE store.sales
    WITH (publish = 'insert, update');

-- Publish inventory to HQ
DROP PUBLICATION IF EXISTS pub_inventory_from_store_001;
CREATE PUBLICATION pub_inventory_from_store_001
    FOR TABLE retail.inventory
    WITH (publish = 'insert, update');

-- Grant replication permissions
GRANT USAGE ON SCHEMA shared TO rep_user;
GRANT USAGE ON SCHEMA store TO rep_user;
GRANT USAGE ON SCHEMA retail TO rep_user;
GRANT SELECT ON shared.customers TO rep_user;
GRANT SELECT ON store.sales TO rep_user;
GRANT SELECT ON retail.inventory TO rep_user;

