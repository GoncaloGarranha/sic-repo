#!/usr/bin/env pwsh
# ==============================================================================
# REPLICATION INITIALIZATION - Pub/Sub Setup
# ==============================================================================
# Cria tables, publications, subscriptions e popula dados de forma ordenada
# ==============================================================================

$ErrorActionPreference = "Stop"

function Write-Success($msg) { Write-Host "✓ $msg" -ForegroundColor Green }
function Write-Error-($msg) { Write-Host "✗ $msg" -ForegroundColor Red }
function Write-Info($msg) { Write-Host "→ $msg" -ForegroundColor Cyan }
function Write-Wait($msg) { Write-Host "⧖ $msg" -ForegroundColor Yellow }

# ==============================================================================
# 1. WAIT FOR DATABASES
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 1: Waiting for databases" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$databases = @(
    @{ name = "HQ"; container = "sic-hq-db"; port = "5432"; db = "hq_service"; user = "postgres"; pwd = "hq_password" }
    @{ name = "Store"; container = "sic-store-db"; port = "5432"; db = "store_service"; user = "postgres"; pwd = "store_password" }
    @{ name = "Stock"; container = "sic-stock-db"; port = "5432"; db = "stock_service"; user = "postgres"; pwd = "stock_password" }
    @{ name = "Sales"; container = "sic-sales-db"; port = "5432"; db = "sales_service"; user = "postgres"; pwd = "sales_password" }
    @{ name = "Payment"; container = "sic-payment-db"; port = "5432"; db = "payment_service"; user = "postgres"; pwd = "payment_password" }
)

foreach ($db in $databases) {
    $ready = $false
    for ($i = 1; $i -le 30; $i++) {
        try {
            $result = docker exec -i $db.container psql -U $db.user -d $db.db -c "SELECT 1" 2>&1
            if ($LASTEXITCODE -eq 0) {
                Write-Success "$($db.name) database is ready"
                $ready = $true
                break
            }
        } catch { }
        
        if ($i -lt 30) {
            Write-Wait "[$i/30] Waiting for $($db.name)..."
            Start-Sleep -Seconds 2
        }
    }
    
    if (-not $ready) {
        Write-Error- "$($db.name) database failed to start!"
        exit 1
    }
}

# ==============================================================================
# 2. CLEANUP SUBSCRIPTIONS (avoid conflicts with DROP TABLE)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 2: Cleanup subscriptions" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$subscriptionsToClean = @(
    @{ container = "sic-hq-db"; db = "hq_service"; subname = "sub_sales_from_online" }
    @{ container = "sic-hq-db"; db = "hq_service"; subname = "sub_sales_from_store" }
)

foreach ($sub in $subscriptionsToClean) {
    Write-Info "Dropping subscription $($sub.subname) from $($sub.container)..."
    $dropSql = "DROP SUBSCRIPTION IF EXISTS $($sub.subname) CASCADE;"
    docker exec -i $sub.container psql -U postgres -d $sub.db -c $dropSql 2>&1 | Out-Null
}

Write-Wait "Waiting 2 seconds for subscriptions to drop..."
Start-Sleep -Seconds 2

# ==============================================================================
# 3. CREATE TABLES (V1 migrations)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 3: Creating tables (V1)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$migrations = @(
    @{ name = "HQ"; container = "sic-hq-db"; db = "hq_service"; file = "hq-service/setup-master/V1__01-schema.sql"; user = "postgres" }
    @{ name = "Store"; container = "sic-store-db"; db = "store_service"; file = "store-service/setup-master/V1__01-schema.sql"; user = "postgres" }
    @{ name = "Stock"; container = "sic-stock-db"; db = "stock_service"; file = "stock-service/setup-master/V1__01-schema.sql"; user = "postgres" }
    @{ name = "Sales"; container = "sic-sales-db"; db = "sales_service"; file = "online-store/sales-service/setup-master/V1__01-schema.sql"; user = "postgres" }
    @{ name = "Payment"; container = "sic-payment-db"; db = "payment_service"; file = "online-store/payment-service/setup-master/V1__01-schema.sql"; user = "postgres" }
)

foreach ($mig in $migrations) {
    Write-Info "Creating tables for $($mig.name)..."
    if (Test-Path $mig.file) {
        $sql = Get-Content $mig.file -Raw
        $result = docker exec -i $mig.container psql -U $mig.user -d $mig.db -c $sql 2>&1
        if ($LASTEXITCODE -eq 0) {
            Write-Success "Tables created for $($mig.name)"
        } else {
            Write-Host "Output: $result"
            Write-Error- "Failed to create tables for $($mig.name)"
        }
    } else {
        Write-Error- "File not found: $($mig.file)"
    }
}

# ==============================================================================
# 4. CREATE PUBLICATIONS (V2 migrations)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 4: Creating publications (V2)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$publications = @(
    @{ name = "HQ"; container = "sic-hq-db"; db = "hq_service"; file = "hq-service/setup-master/V2__02-publications.sql"; user = "postgres" }
    @{ name = "Store"; container = "sic-store-db"; db = "store_service"; file = "store-service/setup-master/V2__02-publications.sql"; user = "postgres" }
    @{ name = "Sales"; container = "sic-sales-db"; db = "sales_service"; file = "online-store/sales-service/setup-master/V2__02-publications.sql"; user = "postgres" }
)

foreach ($pub in $publications) {
    Write-Info "Creating publications for $($pub.name)..."
    if (Test-Path $pub.file) {
        $sql = Get-Content $pub.file -Raw
        $result = docker exec -i $pub.container psql -U $pub.user -d $pub.db -c $sql 2>&1
        if ($LASTEXITCODE -eq 0) {
            Write-Success "Publications created for $($pub.name)"
        } else {
            Write-Host "Output: $result"
            Write-Error- "Failed to create publications for $($pub.name)"
        }
    }
}

# ==============================================================================
# 5. POPULATE HQ DATA (V3 migrations - FIRST!)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 5: Populating HQ data (V3)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Info "Populating HQ data (stores, products, associations)..."
$hqFile = "hq-service/setup-master/V3__03-populate.sql"
if (Test-Path $hqFile) {
    $sql = Get-Content $hqFile -Raw
    $result = docker exec -i sic-hq-db psql -U postgres -d hq_service -c $sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "HQ data populated"
    } else {
        Write-Host "Output: $result"
        Write-Error- "Failed to populate HQ"
    }
}

# ==============================================================================
# 6. CREATE HQ SUBSCRIPTIONS (Store and Stock must receive stores/products first!)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 6: Creating HQ subscriptions (for Store & Stock)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$hqSubscriptions = @(
    @{
        name = "Store → Stores from HQ"
        container = "sic-store-db"
        db = "store_service"
        sql = "CREATE SUBSCRIPTION sub_stores_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_store_metadata WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "Store → Products from HQ"
        container = "sic-store-db"
        db = "store_service"
        sql = "CREATE SUBSCRIPTION sub_products_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_store WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "Stock → Stores from HQ"
        container = "sic-stock-db"
        db = "stock_service"
        sql = "CREATE SUBSCRIPTION sub_stock_stores_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_store_metadata WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "Stock → Products from HQ"
        container = "sic-stock-db"
        db = "stock_service"
        sql = "CREATE SUBSCRIPTION sub_stock_products_from_hq CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_store WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "Sales → Products from HQ"
        container = "sic-sales-db"
        db = "sales_service"
        sql = "CREATE SUBSCRIPTION sub_hq_to_sales CONNECTION 'host=hq-db port=5432 dbname=hq_service user=hq_pub password=hq_password' PUBLICATION pub_product_to_sales WITH (copy_data = true, create_slot = true, enabled = true);"
    }
)

foreach ($sub in $hqSubscriptions) {
    Write-Info "Creating: $($sub.name)"
    $result = docker exec -i $sub.container psql -U postgres -d $sub.db -c $sub.sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "$($sub.name)"
    } else {
        if ($result -match "already exists|duplicate" -or $LASTEXITCODE -eq 0) {
            Write-Success "$($sub.name) (already exists)"
        } else {
            Write-Host "Output: $result"
            Write-Error- "$($sub.name): $result"
        }
    }
    Start-Sleep -Seconds 1
}

# ==============================================================================
# 7. WAIT FOR HQ REPLICATION TO COMPLETE
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 7: Waiting for HQ replication to sync stores/products" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Wait "Waiting 5 seconds for stores/products to replicate..."
Start-Sleep -Seconds 5

# ==============================================================================
# 8. POPULATE STORE DATA (NOW IT HAS stores/products from HQ!)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 8: Populating Store data (V3)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Info "Populating Store data..."
$storeFile = "store-service/setup-master/V3__03-populate.sql"
if (Test-Path $storeFile) {
    $sql = Get-Content $storeFile -Raw
    $result = docker exec -i sic-store-db psql -U postgres -d store_service -c $sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "Store data populated"
    } else {
        Write-Host "Output: $result"
        Write-Error- "Failed to populate Store data"
    }
}

# ==============================================================================
# 9. CREATE STORE→STOCK INVENTORY SUBSCRIPTION (NOW Store HAS inventory!)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 9: Creating Store→Stock inventory subscription" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$storeStockSubscription = @{
    name = "Stock → Inventory from Store"
    container = "sic-stock-db"
    db = "stock_service"
    sql = "CREATE SUBSCRIPTION sub_inventory_from_store CONNECTION 'host=store-db port=5432 dbname=store_service user=rep_user password=rep_password' PUBLICATION pub_inventory_from_store_001 WITH (copy_data = true, create_slot = true, enabled = true);"
}

Write-Info "Creating: $($storeStockSubscription.name)"
$result = docker exec -i $storeStockSubscription.container psql -U postgres -d $storeStockSubscription.db -c $storeStockSubscription.sql 2>&1
if ($LASTEXITCODE -eq 0) {
    Write-Success "$($storeStockSubscription.name)"
} else {
    if ($result -match "already exists|duplicate" -or $LASTEXITCODE -eq 0) {
        Write-Success "$($storeStockSubscription.name) (already exists)"
    } else {
        Write-Host "Output: $result"
        Write-Error- "$($storeStockSubscription.name): $result"
    }
}

# ==============================================================================
# 10. WAIT FOR STORE→STOCK REPLICATION TO COMPLETE
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 10: Waiting for inventory replication to sync" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Wait "Waiting 5 seconds for inventory to replicate..."
Start-Sleep -Seconds 5

# ==============================================================================
# 11. POPULATE REMAINING DATA (Sales, Payment)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 11: Populating remaining data (V3)" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Info "Populating Sales data..."
$salesFile = "online-store/sales-service/setup-master/V3__03-populate.sql"
if (Test-Path $salesFile) {
    $sql = Get-Content $salesFile -Raw
    $result = docker exec -i sic-sales-db psql -U postgres -d sales_service -c $sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "Sales data populated"
    } else {
        Write-Host "Output: $result"
    }
}

Write-Info "Populating Payment data..."
$paymentFile = "online-store/payment-service/setup-master/V3__03-populate.sql"
if (Test-Path $paymentFile) {
    $sql = Get-Content $paymentFile -Raw
    $result = docker exec -i sic-payment-db psql -U postgres -d payment_service -c $sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "Payment data populated"
    } else {
        Write-Host "Output: $result"
    }
}

# ==============================================================================
# 12. CREATE REMAINING SUBSCRIPTIONS (HQ ← Store/Online)
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 12: Creating remaining subscriptions" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

$remainingSubscriptions = @(
    @{
        name = "HQ → Customers from Store"
        container = "sic-hq-db"
        db = "hq_service"
        sql = "CREATE SUBSCRIPTION sub_customers_from_stores CONNECTION 'host=store-db port=5432 dbname=store_service user=rep_user password=rep_password' PUBLICATION pub_customers_to_hq WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "HQ → Sales from Store"
        container = "sic-hq-db"
        db = "hq_service"
        sql = "CREATE SUBSCRIPTION sub_sales_from_store CONNECTION 'host=store-db port=5432 dbname=store_service user=rep_user password=rep_password' PUBLICATION pub_sales_to_hq WITH (copy_data = true, create_slot = true, enabled = true);"
    }
    @{
        name = "HQ → Sales from Online"
        container = "sic-hq-db"
        db = "hq_service"
        sql = "CREATE SUBSCRIPTION sub_sales_from_online CONNECTION 'host=sales-db port=5432 dbname=sales_service user=store_online_sub password=store_online_password' PUBLICATION pub_sales_online WITH (copy_data = true, create_slot = true, enabled = true);"
    }
)

foreach ($sub in $remainingSubscriptions) {
    Write-Info "Creating: $($sub.name)"
    $result = docker exec -i $sub.container psql -U postgres -d $sub.db -c $sub.sql 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "$($sub.name)"
    } else {
        if ($result -match "already exists|duplicate" -or $LASTEXITCODE -eq 0) {
            Write-Success "$($sub.name) (already exists)"
        } else {
            Write-Host "Output: $result"
            Write-Error- "$($sub.name): $result"
        }
    }
    Start-Sleep -Seconds 1
}

# ==============================================================================
# 13. WAIT FOR ALL REPLICATION TO COMPLETE
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 13: Waiting for all replication to complete" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Wait "Waiting 5 seconds for final sync..."
Start-Sleep -Seconds 5

# ==============================================================================
# 14. VERIFY
# ==============================================================================
Write-Host "`n================================================" -ForegroundColor Cyan
Write-Host "Step 14: Verification" -ForegroundColor Cyan
Write-Host "================================================" -ForegroundColor Cyan

Write-Info "HQ Data:"
docker exec -i sic-hq-db psql -U postgres -d hq_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Associations: ' || COUNT(*) FROM hq.local_product_storage;" 2>&1

Write-Info "`nStore Data:"
docker exec -i sic-store-db psql -U postgres -d store_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Inventory: ' || COUNT(*) FROM retail.inventory;" 2>&1

Write-Info "`nStock Data:"
docker exec -i sic-stock-db psql -U postgres -d stock_service -t -c "SELECT 'Stores: ' || COUNT(*) FROM hq.store UNION ALL SELECT 'Products: ' || COUNT(*) FROM hq.product UNION ALL SELECT 'Inventory: ' || COUNT(*) FROM retail.inventory;" 2>&1

Write-Info "`nSubscription Status:"
Write-Host "`n[Store DB]" -ForegroundColor White
docker exec -i sic-store-db psql -U postgres -d store_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

Write-Host "`n[Stock DB]" -ForegroundColor White
docker exec -i sic-stock-db psql -U postgres -d stock_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

Write-Host "`n[HQ DB]" -ForegroundColor White
docker exec -i sic-hq-db psql -U postgres -d hq_service -t -c "SELECT subname || ': ' || (CASE WHEN subenabled THEN 'enabled' ELSE 'disabled' END) FROM pg_subscription;" 2>&1

Write-Host "`n================================================" -ForegroundColor Green
Write-Host "✓ INITIALIZATION COMPLETE!" -ForegroundColor Green
Write-Host "================================================" -ForegroundColor Green
