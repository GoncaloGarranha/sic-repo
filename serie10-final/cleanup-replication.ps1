#!/usr/bin/env pwsh
# ==============================================================================
# CLEANUP REPLICATION - Remove all subscriptions and slots
# ==============================================================================

Write-Host "`n=== CLEANING UP REPLICATION ===" -ForegroundColor Yellow

# Drop all subscriptions and slots
Write-Host "`nDropping Stock subscriptions..." -ForegroundColor Cyan
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stores_from_hq CASCADE;" 2>&1 | Out-Null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stock_stores_from_hq CASCADE;" 2>&1 | Out-Null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_products_from_hq CASCADE;" 2>&1 | Out-Null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stock_products_from_hq CASCADE;" 2>&1 | Out-Null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_inventory_from_store CASCADE;" 2>&1 | Out-Null

Write-Host "Dropping Store subscriptions..." -ForegroundColor Cyan
docker exec -i sic-store-db psql -U postgres -d store_service -c "DROP SUBSCRIPTION IF EXISTS sub_stores_from_hq;" 2>&1 | Out-Null
docker exec -i sic-store-db psql -U postgres -d store_service -c "DROP SUBSCRIPTION IF EXISTS sub_products_from_hq;" 2>&1 | Out-Null

Write-Host "Dropping HQ subscriptions..." -ForegroundColor Cyan
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_customers_from_stores;" 2>&1 | Out-Null
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_inventory_from_store_001;" 2>&1 | Out-Null
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_sales_from_online;" 2>&1 | Out-Null

Write-Host "Dropping Sales subscriptions..." -ForegroundColor Cyan
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "DROP SUBSCRIPTION IF EXISTS sub_hq_to_sales;" 2>&1 | Out-Null

Write-Host "`nDropping replication slots on HQ..." -ForegroundColor Cyan
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 | Out-Null

Write-Host "Dropping replication slots on Store..." -ForegroundColor Cyan
docker exec -i sic-store-db psql -U postgres -d store_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 | Out-Null

Write-Host "Dropping replication slots on Sales..." -ForegroundColor Cyan
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 | Out-Null

Write-Host "`n✓ Cleanup complete!" -ForegroundColor Green
