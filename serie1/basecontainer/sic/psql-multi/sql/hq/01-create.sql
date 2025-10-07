CREATE EXTENSION IF NOT EXISTS postgres_fdw;

CREATE SCHEMA IF NOT EXISTS ext_store_a;
CREATE SCHEMA IF NOT EXISTS ext_store_b;
CREATE SCHEMA IF NOT EXISTS hq_model;

CREATE SERVER store_a_srv FOREIGN DATA WRAPPER postgres_fdw
    OPTIONS (host 'pg-store-a', dbname 'postgres', port '5432');

CREATE SERVER store_b_srv FOREIGN DATA WRAPPER postgres_fdw
    OPTIONS (host 'pg-store-b', dbname 'postgres', port '5432');

CREATE USER MAPPING FOR postgres SERVER store_a_srv OPTIONS (user 'postgres', password 'postgres');
CREATE USER MAPPING FOR postgres SERVER store_b_srv OPTIONS (user 'postgres', password 'postgres');

IMPORT FOREIGN SCHEMA api LIMIT TO (v_store,v_product,v_sales,v_sale_items)
    FROM SERVER store_a_srv INTO ext_store_a;
IMPORT FOREIGN SCHEMA api LIMIT TO (v_store,v_product,v_sales,v_sale_items)
    FROM SERVER store_b_srv INTO ext_store_b;

CREATE OR REPLACE VIEW hq_model.store AS
SELECT * FROM ext_store_a.v_store UNION ALL SELECT * FROM ext_store_b.v_store;

CREATE OR REPLACE VIEW hq_model.product AS
SELECT * FROM ext_store_a.v_product UNION SELECT * FROM ext_store_b.v_product;

CREATE OR REPLACE VIEW hq_model.sale AS
SELECT * FROM ext_store_a.v_sales UNION ALL SELECT * FROM ext_store_b.v_sales;

CREATE OR REPLACE VIEW hq_model.sale_item AS
SELECT * FROM ext_store_a.v_sale_items UNION ALL SELECT * FROM ext_store_b.v_sale_items;

CREATE OR REPLACE VIEW hq_model.sale_detail AS
SELECT s.sale_id,
       s.store_code,
       s.sale_ts::date AS sale_date,
       si.product_id,
       si.qty,
       si.net_amount,
       s.payment_method
FROM hq_model.sale s
         JOIN hq_model.sale_item si USING (sale_id);