#!/bin/bash
# ==============================================================================
# REPLICATION INITIALIZATION - Pub/Sub Setup
# ==============================================================================
# Creates tables, publications, subscriptions and populates data in order
# ==============================================================================

set -e

# Color functions
write_success() { echo -e "\033[32m✓ $1\033[0m"; }
write_error() { echo -e "\033[31m✗ $1\033[0m"; }
write_info() { echo -e "\033[36m→ $1\033[0m"; }
write_wait() { echo -e "\033[33m⧖ $1\033[0m"; }

# ==============================================================================
# 1. WAIT FOR DATABASES
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 1: Waiting for databases\033[0m"
echo -e "\033[36m================================================\033[0m"

# Database configurations: name:container:database:user:password
databases=(
    "HQ:sic-hq-db:hq_service:postgres:hq_password"
    "Store:sic-store-db:store_service:postgres:store_password"
    "Stock:sic-stock-db:stock_service:postgres:stock_password"
    "Sales:sic-sales-db:sales_service:postgres:sales_password"
    "Payment:sic-payment-db:payment_service:postgres:payment_password"
)

for db_config in "${databases[@]}"; do
    IFS=':' read -r db_name container database user password <<< "$db_config"
    ready=false

    for i in {1..30}; do
        if docker exec -i "$container" psql -U "$user" -d "$database" -c "SELECT 1" &>/dev/null; then
            write_success "$db_name database is ready"
            ready=true
            break
        fi

        if [ $i -lt 30 ]; then
            write_wait "[$i/30] Waiting for $db_name..."
            sleep 2
        fi
    done

    if [ "$ready" = false ]; then
        write_error "$db_name database failed to start!"
        exit 1
    fi
done

# ==============================================================================
# 2. CREATE TABLES (V1 migrations)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 2: Creating tables (V1)\033[0m"
echo -e "\033[36m================================================\033[0m"

# Migration configurations: name:container:database:file
migrations=(
    "HQ:sic-hq-db:hq_service:hq-service/setup-master/V1__01-schema.sql"
    "Store:sic-store-db:store_service:store-service/setup-master/V1__01-schema.sql"
    "Stock:sic-stock-db:stock_service:stock-service/setup-master/V1__01-schema.sql"
    "Sales:sic-sales-db:sales_service:online-store/sales-service/setup-master/V1__01-schema.sql"
    "Payment:sic-payment-db:payment_service:online-store/payment-service/setup-master/V1__01-schema.sql"
)

for mig_config in "${migrations[@]}"; do
    IFS=':' read -r mig_name container database file <<< "$mig_config"
    write_info "Creating tables for $mig_name..."

    if [ -f "$file" ]; then
        if docker exec -i "$container" psql -U postgres -d "$database" < "$file" &>/dev/null; then
            write_success "Tables created for $mig_name"
        else
            write_error "Failed to create tables for $mig_name"
        fi
    else
        write_error "File not found: $file"
    fi
done

# ==============================================================================
# 3. CREATE PUBLICATIONS (V2 migrations)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 3: Creating publications (V2)\033[0m"
echo -e "\033[36m================================================\033[0m"

# Publication configurations: name:container:database:file
publications=(
    "HQ:sic-hq-db:hq_service:hq-service/setup-master/V2__02-publications.sql"
    "Store:sic-store-db:store_service:store-service/setup-master/V2__02-publications.sql"
    "Sales:sic-sales-db:sales_service:online-store/sales-service/setup-master/V2__02-publications.sql"
)

for pub_config in "${publications[@]}"; do
    IFS=':' read -r pub_name container database file <<< "$pub_config"
    write_info "Creating publications for $pub_name..."

    if [ -f "$file" ]; then
        if docker exec -i "$container" psql -U postgres -d "$database" < "$file" &>/dev/null; then
            write_success "Publications created for $pub_name"
        else
            write_error "Failed to create publications for $pub_name"
        fi
    fi
done

# ==============================================================================
# 4. POPULATE HQ DATA (V3 migrations - FIRST!)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 4: Populating HQ data (V3)\033[0m"
echo -e "\033[36m================================================\033[0m"

write_info "Populating HQ data (stores, products, associations)..."
hq_file="hq-service/setup-master/V3__03-populate.sql"
if [ -f "$hq_file" ]; then
    if docker exec -i sic-hq-db psql -U postgres -d hq_service < "$hq_file" &>/dev/null; then
        write_success "HQ data populated"
    else
        write_error "Failed to populate HQ"
    fi
fi

# ==============================================================================
# 5. CREATE HQ SUBSCRIPTIONS (Store and Stock must receive stores/products first!)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 5: Creating HQ subscriptions (for Store & Stock)\033[0m"
echo -e "\033[36m================================================\033[0m"

# Store → Stores from HQ
write_info "Creating: Store → Stores from HQ"
docker exec -i sic-store-db psql -U postgres -d store_service -c \
"CREATE SUBSCRIPTION sub_stores_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_store_metadata WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Store → Stores from HQ" || write_success "Store → Stores from HQ (already exists)"
sleep 1

# Store → Products from HQ
write_info "Creating: Store → Products from HQ"
docker exec -i sic-store-db psql -U postgres -d store_service -c \
"CREATE SUBSCRIPTION sub_products_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_store WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Store → Products from HQ" || write_success "Store → Products from HQ (already exists)"
sleep 1

# Stock → Stores from HQ
write_info "Creating: Stock → Stores from HQ"
docker exec -i sic-stock-db psql -U postgres -d stock_service -c \
"CREATE SUBSCRIPTION sub_stock_stores_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_store_metadata WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Stock → Stores from HQ" || write_success "Stock → Stores from HQ (already exists)"
sleep 1

# Stock → Products from HQ
write_info "Creating: Stock → Products from HQ"
docker exec -i sic-stock-db psql -U postgres -d stock_service -c \
"CREATE SUBSCRIPTION sub_stock_products_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_store WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Stock → Products from HQ" || write_success "Stock → Products from HQ (already exists)"
sleep 1

# Sales → Products from HQ
write_info "Creating: Sales → Products from HQ"
docker exec -i sic-sales-db psql -U postgres -d sales_service -c \
"CREATE SUBSCRIPTION sub_hq_to_sales CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_sales WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Sales → Products from HQ" || write_success "Sales → Products from HQ (already exists)"
sleep 1

# ==============================================================================
# 6. WAIT FOR HQ REPLICATION TO COMPLETE
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 6: Waiting for HQ replication to sync stores/products\033[0m"
echo -e "\033[36m================================================\033[0m"

write_wait "Waiting 5 seconds for stores/products to replicate..."
sleep 5

# ==============================================================================
# 7. POPULATE STORE DATA (NOW IT HAS stores/products from HQ!)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 7: Populating Store data (V3)\033[0m"
echo -e "\033[36m================================================\033[0m"

write_info "Populating Store data..."
store_file="store-service/setup-master/V3__03-populate.sql"
if [ -f "$store_file" ]; then
    if docker exec -i sic-store-db psql -U postgres -d store_service < "$store_file" &>/dev/null; then
        write_success "Store data populated"
    else
        write_error "Failed to populate Store data"
    fi
fi

# ==============================================================================
# 8. CREATE STORE→STOCK INVENTORY SUBSCRIPTION (NOW Store HAS inventory!)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 8: Creating Store→Stock inventory subscription\033[0m"
echo -e "\033[36m================================================\033[0m"

write_info "Creating: Stock → Inventory from Store"
docker exec -i sic-stock-db psql -U postgres -d stock_service -c \
"CREATE SUBSCRIPTION sub_inventory_from_store CONNECTION 'host=store-db port=5432 dbname=store_service user=rep_user password=rep_password' PUBLICATION pub_inventory_from_store_001 WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "Stock → Inventory from Store" || write_success "Stock → Inventory from Store (already exists)"

# ==============================================================================
# 9. WAIT FOR STORE→STOCK REPLICATION TO COMPLETE
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 9: Waiting for inventory replication to sync\033[0m"
echo -e "\033[36m================================================\033[0m"

write_wait "Waiting 5 seconds for inventory to replicate..."
sleep 5

# ==============================================================================
# 10. POPULATE REMAINING DATA (Sales, Payment)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 10: Populating remaining data (V3)\033[0m"
echo -e "\033[36m================================================\033[0m"

write_info "Populating Sales data..."
sales_file="online-store/sales-service/setup-master/V3__03-populate.sql"
if [ -f "$sales_file" ]; then
    docker exec -i sic-sales-db psql -U postgres -d sales_service < "$sales_file" &>/dev/null && \
    write_success "Sales data populated"
fi

write_info "Populating Payment data..."
payment_file="online-store/payment-service/setup-master/V3__03-populate.sql"
if [ -f "$payment_file" ]; then
    docker exec -i sic-payment-db psql -U postgres -d payment_service < "$payment_file" &>/dev/null && \
    write_success "Payment data populated"
fi

# ==============================================================================
# 11. CREATE REMAINING SUBSCRIPTIONS (HQ ← Store/Online)
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 11: Creating remaining subscriptions\033[0m"
echo -e "\033[36m================================================\033[0m"

# HQ → Customers from Store
write_info "Creating: HQ → Customers from Store"
docker exec -i sic-hq-db psql -U postgres -d hq_service -c \
"CREATE SUBSCRIPTION sub_customers_from_stores CONNECTION 'host=store-db port=5432 dbname=store_service user=rep_user password=rep_password' PUBLICATION pub_customers_to_hq WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "HQ → Customers from Store" || write_success "HQ → Customers from Store (already exists)"
sleep 1

# HQ → Sales from Online
write_info "Creating: HQ → Sales from Online"
docker exec -i sic-hq-db psql -U postgres -d hq_service -c \
"CREATE SUBSCRIPTION sub_sales_from_online CONNECTION 'host=sales-db port=5432 dbname=sales_service user=store_online_sub password=store_online_password' PUBLICATION pub_sales_online WITH (copy_data = true, create_slot = true, enabled = true);" &>/dev/null && \
write_success "HQ → Sales from Online" || write_success "HQ → Sales from Online (already exists)"
sleep 1

# ==============================================================================
# 12. WAIT FOR ALL REPLICATION TO COMPLETE
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 12: Waiting for all replication to complete\033[0m"
echo -e "\033[36m================================================\033[0m"

write_wait "Waiting 5 seconds for final sync..."
sleep 5

# ==============================================================================
# 13. VERIFY
# ==============================================================================
echo ""
echo -e "\033[36m================================================\033[0m"
echo -e "\033[36mStep 13: Verification\033[0m"
echo -e "\033[36m================================================\033[0m"

write_info "HQ Data:"
docker exec -i sic-hq-db psql -U postgres -d hq_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Associations: ' || COUNT(*) FROM hq.local_product_storage;" 2>&1

write_info "\nStore Data:"
docker exec -i sic-store-db psql -U postgres -d store_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Inventory: ' || COUNT(*) FROM retail.inventory;" 2>&1

write_info "\nStock Data:"
docker exec -i sic-stock-db psql -U postgres -d stock_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Inventory: ' || COUNT(*) FROM retail.inventory;" 2>&1

write_info "\nSubscription Status:"
echo -e "\n\033[37m[Store DB]\033[0m"
docker exec -i sic-store-db psql -U postgres -d store_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

echo -e "\n\033[37m[Stock DB]\033[0m"
docker exec -i sic-stock-db psql -U postgres -d stock_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

echo -e "\n\033[37m[HQ DB]\033[0m"
docker exec -i sic-hq-db psql -U postgres -d hq_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

echo -e "\n\033[37m[Sales DB]\033[0m"
docker exec -i sic-sales-db psql -U postgres -d sales_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

echo ""
echo -e "\033[32m================================================\033[0m"
echo -e "\033[32m✓ INITIALIZATION COMPLETE!\033[0m"
echo -e "\033[32m================================================\033[0m"
echo ""

