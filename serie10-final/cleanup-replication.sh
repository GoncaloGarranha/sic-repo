#!/bin/bash
# ==============================================================================
# CLEANUP REPLICATION - Remove all subscriptions and slots
# ==============================================================================

echo ""
echo "=== CLEANING UP REPLICATION ==="

# Drop all subscriptions and slots
echo ""
echo "Dropping Stock subscriptions..."
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stores_from_hq CASCADE;" 2>&1 > /dev/null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stock_stores_from_hq CASCADE;" 2>&1 > /dev/null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_products_from_hq CASCADE;" 2>&1 > /dev/null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_stock_products_from_hq CASCADE;" 2>&1 > /dev/null
docker exec -i sic-stock-db psql -U postgres -d stock_service -c "DROP SUBSCRIPTION IF EXISTS sub_inventory_from_store CASCADE;" 2>&1 > /dev/null

echo "Dropping Store subscriptions..."
docker exec -i sic-store-db psql -U postgres -d store_service -c "DROP SUBSCRIPTION IF EXISTS sub_stores_from_hq;" 2>&1 > /dev/null
docker exec -i sic-store-db psql -U postgres -d store_service -c "DROP SUBSCRIPTION IF EXISTS sub_products_from_hq;" 2>&1 > /dev/null

echo "Dropping HQ subscriptions..."
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_customers_from_stores;" 2>&1 > /dev/null
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_inventory_from_store_001;" 2>&1 > /dev/null
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "DROP SUBSCRIPTION IF EXISTS sub_sales_from_online;" 2>&1 > /dev/null

echo "Dropping Sales subscriptions..."
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "DROP SUBSCRIPTION IF EXISTS sub_hq_to_sales;" 2>&1 > /dev/null

echo ""
echo "Dropping replication slots on HQ..."
docker exec -i sic-hq-db psql -U postgres -d hq_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 > /dev/null

echo "Dropping replication slots on Store..."
docker exec -i sic-store-db psql -U postgres -d store_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 > /dev/null

echo "Dropping replication slots on Sales..."
docker exec -i sic-sales-db psql -U postgres -d sales_service -c "SELECT pg_drop_replication_slot(slot_name) FROM pg_replication_slots WHERE slot_name LIKE 'sub_%';" 2>&1 > /dev/null

echo ""
echo "✓ Cleanup complete!"
echo ""

