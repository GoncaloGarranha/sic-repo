#!/usr/bin/env pwsh
# ==============================================================================
# CREATE SUBSCRIPTIONS - Serie 10 Final
# ==============================================================================
# Este script cria todas as subscriptions de replicação lógica PostgreSQL
# Deve ser executado DEPOIS de `docker-compose up -d` e as DBs estarem healthy
# ==============================================================================

Write-Host "`n==============================================================" -ForegroundColor Cyan
Write-Host "  CREATING POSTGRESQL LOGICAL REPLICATION SUBSCRIPTIONS" -ForegroundColor Cyan
Write-Host "==============================================================" -ForegroundColor Cyan

# Aguardar que as DBs estejam prontas
Write-Host "`nWaiting for databases to be healthy..." -ForegroundColor Yellow
Start-Sleep -Seconds 5

# ==============================================================================
# 1. STORE-SERVICE SUBSCRIPTIONS
# ==============================================================================
Write-Host "`n[1/4] Store Service Subscriptions..." -ForegroundColor Green

# Subscribe to stores from HQ
Write-Host "  → sub_stores_from_hq" -ForegroundColor Gray
docker exec -i sic-store-db psql -U postgres -d store_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_stores_from_hq') THEN
        CREATE SUBSCRIPTION sub_stores_from_hq
            CONNECTION 'host=hq-db port=5432 dbname=hq_service user=postgres password=hq_password'
            PUBLICATION pub_store_metadata
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_stores_from_hq created';
    ELSE
        RAISE NOTICE 'Subscription sub_stores_from_hq already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# Subscribe to products from HQ
Write-Host "  → sub_products_from_hq" -ForegroundColor Gray
docker exec -i sic-store-db psql -U postgres -d store_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_products_from_hq') THEN
        CREATE SUBSCRIPTION sub_products_from_hq
            CONNECTION 'host=hq-db port=5432 dbname=hq_service user=postgres password=hq_password'
            PUBLICATION pub_product_to_store
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_products_from_hq created';
    ELSE
        RAISE NOTICE 'Subscription sub_products_from_hq already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# ==============================================================================
# 2. STOCK-SERVICE SUBSCRIPTIONS
# ==============================================================================
Write-Host "`n[2/4] Stock Service Subscriptions..." -ForegroundColor Green

# Subscribe to stores from HQ
Write-Host "  → sub_stores_from_hq" -ForegroundColor Gray
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_stores_from_hq') THEN
        CREATE SUBSCRIPTION sub_stores_from_hq
            CONNECTION 'host=hq-db port=5432 dbname=hq_service user=postgres password=hq_password'
            PUBLICATION pub_store_metadata
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_stores_from_hq created';
    ELSE
        RAISE NOTICE 'Subscription sub_stores_from_hq already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# Subscribe to products from HQ
Write-Host "  → sub_products_from_hq" -ForegroundColor Gray
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_products_from_hq') THEN
        CREATE SUBSCRIPTION sub_products_from_hq
            CONNECTION 'host=hq-db port=5432 dbname=hq_service user=postgres password=hq_password'
            PUBLICATION pub_product_to_store
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_products_from_hq created';
    ELSE
        RAISE NOTICE 'Subscription sub_products_from_hq already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# ==============================================================================
# 3. SALES-SERVICE SUBSCRIPTIONS
# ==============================================================================
Write-Host "`n[3/4] Sales Service Subscriptions..." -ForegroundColor Green

# Subscribe to HQ data (stores, products)
Write-Host "  → sub_hq_to_sales" -ForegroundColor Gray
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_hq_to_sales') THEN
        CREATE SUBSCRIPTION sub_hq_to_sales
            CONNECTION 'host=hq-db port=5432 dbname=hq_service user=postgres password=hq_password'
            PUBLICATION pub_product_to_sales
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_hq_to_sales created';
    ELSE
        RAISE NOTICE 'Subscription sub_hq_to_sales already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# ==============================================================================
# 4. HQ-SERVICE SUBSCRIPTIONS (receives data from stores and sales)
# ==============================================================================
Write-Host "`n[4/4] HQ Service Subscriptions..." -ForegroundColor Green

# Subscribe to customers from stores
Write-Host "  → sub_customers_from_stores" -ForegroundColor Gray
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_customers_from_stores') THEN
        CREATE SUBSCRIPTION sub_customers_from_stores
            CONNECTION 'host=store-db port=5432 dbname=store_service user=postgres password=store_password'
            PUBLICATION pub_customers_to_hq
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_customers_from_stores created';
    ELSE
        RAISE NOTICE 'Subscription sub_customers_from_stores already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# Subscribe to inventory from store
Write-Host "  → sub_inventory_from_store_001" -ForegroundColor Gray
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_inventory_from_store_001') THEN
        CREATE SUBSCRIPTION sub_inventory_from_store_001
            CONNECTION 'host=store-db port=5432 dbname=store_service user=postgres password=store_password'
            PUBLICATION pub_inventory_from_store_001
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_inventory_from_store_001 created';
    ELSE
        RAISE NOTICE 'Subscription sub_inventory_from_store_001 already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# Subscribe to sales from online store
Write-Host "  → sub_sales_from_online" -ForegroundColor Gray
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_subscription WHERE subname = 'sub_sales_from_online') THEN
        CREATE SUBSCRIPTION sub_sales_from_online
            CONNECTION 'host=sales-db port=5432 dbname=sales_service user=postgres password=sales_password'
            PUBLICATION pub_sales_online
            WITH (copy_data = true, create_slot = true, enabled = true);
        RAISE NOTICE '✓ Subscription sub_sales_from_online created';
    ELSE
        RAISE NOTICE 'Subscription sub_sales_from_online already exists';
    END IF;
END `$`$;
" 2>&1 | Out-Null

# ==============================================================================
# VERIFICATION
# ==============================================================================
Write-Host "`n==============================================================" -ForegroundColor Cyan
Write-Host "  VERIFICATION" -ForegroundColor Cyan
Write-Host "==============================================================" -ForegroundColor Cyan

Write-Host "`nChecking subscription status..." -ForegroundColor Yellow

Write-Host "`n[HQ DB] Subscriptions:" -ForegroundColor White
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "SELECT subname, subenabled FROM pg_subscription;" -t

Write-Host "`n[Store DB] Subscriptions:" -ForegroundColor White
docker exec -i sic-store-db psql -U postgres -d store_service -c "SELECT subname, subenabled FROM pg_subscription;" -t

Write-Host "`n[Stock DB] Subscriptions:" -ForegroundColor White
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "SELECT subname, subenabled FROM pg_subscription;" -t

Write-Host "`n[Sales DB] Subscriptions:" -ForegroundColor White
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "SELECT subname, subenabled FROM pg_subscription;" -t

Write-Host "`n==============================================================" -ForegroundColor Green
Write-Host "  ✓ ALL SUBSCRIPTIONS CREATED" -ForegroundColor Green
Write-Host "==============================================================" -ForegroundColor Green
Write-Host ""
