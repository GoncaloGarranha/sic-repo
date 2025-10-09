# Comprehensive Project Analysis: Distributed Sales System with PostgreSQL Logical Replication

**Analysis Date:** 9 October 2025  
**PostgreSQL Version:** 17  
**Architecture:** Hub-and-Spoke Distributed Database

---

## Table of Contents
1. [What Is Implemented](#1-what-is-implemented)
2. [How It Is Implemented](#2-how-it-is-implemented)
3. [Trade-offs](#3-trade-offs-of-this-architecture)
4. [Critical Errors and Issues](#4-critical-errors-and-issues)
5. [Additional Concerns](#5-additional-concerns)
6. [Recommended Fixes](#6-recommended-fixes)

---

## 1. WHAT IS IMPLEMENTED

### System Architecture
The project implements a **3-node distributed database system** representing:
- **HQ (Headquarters)** - Central database on port 5435
- **Store A** - Retail location database on port 5433
- **Store B** - Retail location database on port 5434

### Data Flow Model
This is a **bidirectional logical replication** setup:
- **HQ → Stores**: Product catalog distribution
- **Stores → HQ**: Sales data, store information, and inventory aggregation

### Core Entities
1. **Products** - Managed centrally at HQ, replicated to stores
2. **Customers** - Stored locally with PII protection
3. **Sales** - Generated at stores, replicated to HQ
4. **Store Information** - Originated at stores, replicated to HQ
5. **Inventory** - Managed at stores, replicated to HQ

### Replication Topology

```
                    ┌─────────────┐
                    │     HQ      │
                    │   (5435)    │
                    └─────────────┘
                          │
        ┌─────────────────┼─────────────────┐
        │                 │                 │
    pub_product       sub_sales       sub_store
    sub_inv              │                 │
        │                 │                 │
        ▼                 ▼                 ▼
┌─────────────┐                   ┌─────────────┐
│   Store A   │                   │   Store B   │
│   (5433)    │                   │   (5434)    │
└─────────────┘                   └─────────────┘
      │                                 │
  sub_product                       sub_product
  pub_sales                         pub_sales
  pub_stores                        pub_stores
  pub_inv                           pub_inv
```

---

## 2. HOW IT IS IMPLEMENTED

### A. Infrastructure Layer (Docker Compose)

#### Container Configuration
```yaml
3 PostgreSQL 17 containers
- Independent volumes for data persistence
- Custom network configuration (implicit Docker network)
- Exposed ports for external access
```

#### Design Choices

**PostgreSQL 17**
- Latest version with mature logical replication
- Improved performance and stability
- Better monitoring capabilities

**Separate Ports**
- Allows all databases to run on same host
- Facilitates development and testing
- Easy access for administration tools

**Named Volumes**
- Data persists across container restarts
- Prevents accidental data loss
- Enables backup strategies

**Logical Replication Enabled at Startup**
```bash
wal_level=logical          # Enables logical replication
max_wal_senders=10         # Allows up to 10 concurrent replication streams
max_replication_slots=10   # Supports 10 replication slots
max_worker_processes=10    # Worker processes for parallel operations
```

**Rationale for Parameters:**
- `wal_level=logical`: Required for logical replication (vs. physical replication)
- `max_wal_senders=10`: Supports multiple concurrent subscribers (overkill for 3 nodes, but future-proof)
- `max_replication_slots=10`: Each subscription needs a slot; allows growth
- `max_worker_processes=10`: Ensures enough workers for parallel replication

### B. Schema Design

#### HQ Database Structure
```sql
hq.product          -- Master product catalog (PUBLICATION)
hq.sales            -- Aggregated sales from all stores (SUBSCRIPTION)
hq.store            -- Store registry (SUBSCRIPTION)
hq.inventory        -- Consolidated inventory (SUBSCRIPTION)
```

**Design Philosophy:**
- Single schema `hq.*` for clarity
- Clear namespace isolation
- Centralized analytics and reporting
- Read-only for stores (products)

#### Store Databases Structure
```sql
privacy.customers   -- PII data (NEVER replicated) ⚠️
catalog.store       -- Store info (PUBLISHED to HQ)
catalog.product     -- Product catalog (SUBSCRIBED from HQ)
sales.sales         -- Sales transactions (PUBLISHED to HQ)
sales.payments      -- Payment details (NOT replicated)
sales.sale_item     -- Line items (NOT replicated)
stock.inventory     -- Stock levels (PUBLISHED to HQ)
stock.stock_movement -- Stock movements (NOT replicated)
shared.*            -- Reserved for secure views (not implemented)
```

**Critical Design Choice: Schema-Based Data Segregation**

| Schema | Purpose | Replication |
|--------|---------|-------------|
| `privacy.*` | PII isolation (GDPR/privacy compliance) | NEVER |
| `catalog.*` | Reference data | Bidirectional |
| `sales.*` | Transactional data | Store → HQ |
| `stock.*` | Inventory management | Store → HQ |
| `shared.*` | Secure views | Not implemented |

**Benefits of This Approach:**
- ✅ Fine-grained replication control
- ✅ Clear data ownership
- ✅ Easy to understand and maintain
- ✅ Supports compliance requirements
- ✅ Enables selective replication

### C. Replication Architecture

#### HQ Publications
```sql
pub_product → hq.product
```

**Purpose:** Distribute master product catalog to all stores

#### HQ Subscriptions
```sql
sub_sales_a → FROM store-a pub_sales
sub_sales_b → FROM store-b pub_sales
sub_store_a → FROM store-a pub_stores
sub_store_b → FROM store-b pub_stores
sub_inv_a   → FROM store-a pub_inv
sub_inv_b   → FROM store-b pub_inv
```

**Purpose:** Aggregate operational data from all stores for analytics

#### Store Publications
```sql
pub_stores → catalog.store      (Store metadata)
pub_sales  → sales.sales        (Sales transactions) ⚠️ ERROR in code!
pub_inv    → stock.inventory    (Inventory levels)
```

#### Store Subscriptions
```sql
sub_product → FROM hq pub_product
```

**Purpose:** Receive current product catalog from headquarters

### D. Security Implementation

#### Replication Users
```sql
HQ:      hq_sub (password: hq_password)
Store A: store_a_sub (password: store_a_password)
Store B: store_b_sub (password: store_b_password)
```

#### Permissions
```sql
CREATE ROLE hq_sub WITH LOGIN REPLICATION PASSWORD 'hq_password';
```

**Granted Privileges:**
- `LOGIN`: Can connect to database
- `REPLICATION`: Can create replication connections

**Security Model:**
- Each location has dedicated replication user
- Role-based access control
- Separate credentials per environment

#### PII Protection Strategy

**Approach:** Pseudonymization through ID references

```sql
-- Store: Full customer data
privacy.customers (
    customer_id UUID,     -- Pseudonym
    customer_name TEXT,   -- PII (stays local)
    email TEXT,           -- PII (stays local)
    phone TEXT            -- PII (stays local)
)

-- Replicated to HQ: Only IDs
sales.sales (
    customer_id UUID      -- Reference only, no PII
)
```

**Benefits:**
- ✅ GDPR compliance (data minimization)
- ✅ Reduced breach impact
- ✅ Right to be forgotten (local deletion)
- ✅ Data sovereignty maintained

### E. Data Types and Constraints

#### UUID Primary Keys
```sql
product_id UUID PRIMARY KEY DEFAULT gen_random_uuid()
```

**Rationale:**
- ✅ No ID collision risk in distributed system
- ✅ No central ID authority needed
- ✅ Can generate offline
- ✅ Globally unique
- ❌ Larger storage than BIGINT (16 bytes vs 8 bytes)
- ❌ Less human-readable

#### Precision Timestamps
```sql
created_at TIMESTAMPTZ(3) NOT NULL
```

**Rationale:**
- `TIMESTAMPTZ`: Timezone-aware (crucial for multi-location system)
- `(3)`: Millisecond precision for transaction ordering
- `NOT NULL`: Always know when event occurred

#### Financial Data
```sql
total_net NUMERIC(12,2) NOT NULL
```

**Rationale:**
- `NUMERIC`: Exact decimal arithmetic (no floating-point errors)
- `(12,2)`: Up to 999,999,999,999.99 (billions with cent precision)
- Critical for financial accuracy

**Alternative Approaches:**
- `MONEY` type: Limited to single currency
- `BIGINT` (cents): Fast but requires conversion logic
- `DECIMAL`: Synonym for NUMERIC

#### Inventory Quantities
```sql
qty_on_hand NUMERIC(12,3) NOT NULL
```

**Rationale:**
- `(12,3)`: Supports fractional quantities (0.001 precision)
- Handles products sold by weight/volume
- Examples: 2.5kg of flour, 0.75L of oil

#### Check Constraints
```sql
CHECK (total_discount >= 0)
CHECK (quantity > 0)
```

**Purpose:**
- Data validation at database level
- Prevents negative prices/quantities
- Ensures business rule compliance

---

## 3. TRADE-OFFS OF THIS ARCHITECTURE

### ✅ ADVANTAGES

#### 1. Data Sovereignty
- **Stores own their customer PII**
  - No central PII repository
  - Reduced compliance burden at HQ
  - Each store responsible for local regulations

- **Compliance with GDPR/data protection laws**
  - Right to be forgotten: Delete local only
  - Data minimization: Only essential data replicated
  - Purpose limitation: HQ only gets sales metadata

- **No central point of PII vulnerability**
  - Breach at HQ doesn't expose customer names/emails
  - Distributed risk model
  - Easier to achieve compliance certifications

#### 2. Operational Resilience
- **Stores can operate independently if HQ connection fails**
  - Local database remains operational
  - Sales continue uninterrupted
  - Data syncs when connection restored

- **Each database has full autonomy**
  - No split-brain scenarios
  - Local transactions don't wait for HQ
  - Zero network latency for local operations

- **Read/write locally without network latency**
  - Fast POS transactions
  - No WAN dependency for sales
  - Better customer experience

#### 3. Scalability
- **Easy to add new stores**
  - Add new Docker container
  - Create subscription at HQ
  - Minimal configuration changes

- **Linear scaling**
  - Each store independent
  - No central bottleneck
  - Can have 100s of stores

- **No single point of failure**
  - HQ down: Stores continue
  - Store down: Others unaffected
  - Distributed load

#### 4. Near Real-Time Analytics
- **HQ gets continuous sales data feed**
  - Replication lag typically < 1 second
  - No batch processing delay
  - Live dashboards possible

- **No batch ETL needed**
  - Changes stream automatically
  - No scheduled jobs
  - Simpler architecture

- **Sub-second replication lag (typically)**
  - Fast enough for most business needs
  - Good for inventory decisions
  - Supports real-time reporting

#### 5. Flexibility
- **Each store can have custom fields**
  - Local extensions possible
  - Different business rules
  - Regional variations

- **Schema evolution per location**
  - Test changes at one store
  - Gradual rollout
  - Reduced deployment risk

- **Different product catalogs possible**
  - Regional products
  - Seasonal variations
  - Store-specific inventory

### ⚠️ DISADVANTAGES

#### 1. Complexity
- **Managing 6+ replication streams**
  - Each needs monitoring
  - Configuration management overhead
  - More moving parts to break

- **Monitoring slot lag and conflicts**
  - Need specialized tools
  - Requires PostgreSQL expertise
  - Alert fatigue possible

- **Debugging replication failures**
  - Cryptic error messages
  - Network vs. schema vs. data issues
  - Requires deep PostgreSQL knowledge

#### 2. Consistency Challenges
- **Eventual consistency only**
  - No ACID across databases
  - Temporary inconsistencies normal
  - Need application awareness

- **No distributed transactions**
  - Can't guarantee atomicity across sites
  - Compensating transactions needed
  - Saga patterns required

- **Potential for temporary inconsistencies**
  - Example: Product price update in flight
  - Store A sees new price, Store B sees old price
  - Time window for discrepancies

#### 3. Conflict Resolution
- **No automatic conflict resolution**
  - PostgreSQL logical replication doesn't handle conflicts
  - Manual intervention required
  - Potential for data loss

- **Scenarios causing conflicts:**
  - Two stores update same product simultaneously
  - Network partition with writes both sides
  - Schema changes during active replication

- **Strategies needed:**
  - Last-write-wins (loses data)
  - First-write-wins (loses data)
  - Custom resolution logic
  - Conflict-free replicated data types (CRDTs)

#### 4. Network Dependency
- **Requires stable connections**
  - Replication stops if network down
  - Data accumulates in WAL
  - Can fill disk if prolonged

- **Replication lag on poor networks**
  - Satellite/slow connections problematic
  - High latency affects throughput
  - Bandwidth constraints

- **Slot bloat if subscriber offline**
  - WAL files retained indefinitely
  - Disk space exhaustion risk
  - Manual cleanup required

#### 5. Schema Migration Complexity
- **Changes must be coordinated**
  - All nodes need compatible schemas
  - Timing windows critical
  - Rollback difficult

- **Adding columns requires careful planning**
  - Add to publisher first? Or subscriber?
  - Default values needed
  - Replication can break during migration

- **Breaking changes can break replication**
  - Dropping columns stops replication
  - Type changes cause errors
  - Constraint additions problematic

#### 6. Resource Overhead
- **WAL accumulation**
  - More disk I/O
  - Larger backup sizes
  - Longer PITR recovery

- **Storage for replication slots**
  - Each slot retains WAL
  - Can be gigabytes per slot
  - Monitoring essential

- **CPU for decoding changes**
  - Logical decoding is CPU-intensive
  - Output plugin overhead
  - Can impact OLTP performance

---

## 4. CRITICAL ERRORS AND ISSUES

### 🔴 ERROR 1: Wrong Publication in Store-A

**Location:** `store-a/01-create.sql:85`

**Current Code:**
```sql
DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE catalog.store;  -- ❌ WRONG TABLE!
```

**Should Be:**
```sql
DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE sales.sales;  -- ✅ CORRECT
```

**Impact:**
- ❌ Sales data is NOT being replicated to HQ
- ❌ HQ subscription `sub_sales_a` subscribing to wrong table
- ❌ `hq.sales` will be empty for Store A
- ❌ Analytics and reporting broken
- ❌ Inventory decisions based on incomplete data

**How to Detect:**
```sql
-- At HQ, check for Store A sales
SELECT COUNT(*) FROM hq.sales WHERE store_id IN (
    SELECT store_id FROM hq.store WHERE code = 'A'
);
-- Expected: > 0, Actual: 0
```

---

### 🔴 ERROR 2: Wrong Publication in Store-B

**Location:** `store-b/01-create.sql:85`

**Current Code:**
```sql
DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE catalog.store;  -- ❌ WRONG TABLE!
```

**Should Be:**
```sql
DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE sales.sales;  -- ✅ CORRECT
```

**Impact:** Same as ERROR 1, but for Store B

---

### 🔴 ERROR 3: Inconsistent Publication Names

**Store-A:** `pub_stores` (plural)  
**Store-B:** `pub_store` (singular)

**Locations:**
- `store-a/01-create.sql:44` → `pub_stores`
- `store-b/01-create.sql:45` → `pub_store`

**Impact:**
- ⚠️ Minor, but inconsistent naming convention
- Makes documentation confusing
- Harder to maintain scripts
- Potential copy-paste errors

**Recommendation:** Standardize on `pub_stores` (plural)

---

### 🔴 ERROR 4: Missing Table References in Data Files

**Location:** `store-a/02-data.sql` and `store-b/02-data.sql`

**Current Code:**
```sql
INSERT INTO ref.store VALUES ('A','Loja A','Lisboa');
INSERT INTO ref.product VALUES ...;
INSERT INTO sec.customer (name,email) VALUES ...;
INSERT INTO core.sale ...;
INSERT INTO core.sale_item ...;
```

**Problem:** These schemas don't exist! Should be:
- `ref.store` → `catalog.store`
- `ref.product` → `catalog.product`
- `sec.customer` → `privacy.customers`
- `core.sale` → `sales.sales`
- `core.sale_item` → `sales.sale_item`

**Impact:**
- ❌ Data initialization will FAIL completely
- ❌ `psql` will return errors
- ❌ Empty databases
- ❌ System won't work at all

**Error Message:**
```
ERROR:  schema "ref" does not exist
LINE 1: INSERT INTO ref.store VALUES ...
```

---

### 🔴 ERROR 5: Column Mismatch in Data Inserts

**Location:** `store-a/02-data.sql` and `store-b/02-data.sql`

**Current Code:**
```sql
INSERT INTO ref.store VALUES ('A','Loja A','Lisboa');
```

**Actual Table Definition:**
```sql
CREATE TABLE catalog.store (
    store_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    city       TEXT,
    phone      TEXT,
    timezone   TEXT,
    created_at TIMESTAMPTZ(3) NOT NULL,
    updated_at TIMESTAMPTZ(3) NOT NULL
);
```

**Problem:**
- Missing `store_id` (UUID, should be generated or provided)
- Missing `phone` (can be NULL)
- Missing `timezone` (can be NULL)
- Missing `created_at` (required)
- Missing `updated_at` (required)

**Should Be:**
```sql
INSERT INTO catalog.store (code, store_name, city, created_at, updated_at)
VALUES ('A', 'Loja A', 'Lisboa', NOW(), NOW());
```

---

### 🔴 ERROR 6: Subscription Timing and Hostname Issues

**Location:** `hq/01-create.sql:46-49`

**Current Code:**
```sql
CREATE SUBSCRIPTION sub_sales_a
    CONNECTION 'host=store-a-server port=5433 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);
```

**Problems:**

1. **Wrong hostname:** `store-a-server` doesn't exist
   - Docker service name is `pg-store-a`
   - Should use service name for Docker network DNS

2. **Wrong port:** 5433 is the HOST port
   - Inside Docker network, all PostgreSQL containers listen on 5432
   - External port mapping doesn't apply internally

3. **Subscription created before publication exists**
   - If HQ starts first, store publications don't exist yet
   - Creates chicken-and-egg problem

**Should Be:**
```sql
CREATE SUBSCRIPTION sub_sales_a
    CONNECTION 'host=pg-store-a port=5432 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);
```

**All Subscription Fixes Needed:**
- `store-a-server` → `pg-store-a`
- `store-b-server` → `pg-store-b`
- `sic-sales-multi-pg-hq-1` → `pg-hq`
- All `port=5433` or `port=5434` → `port=5432`

---

### 🔴 ERROR 7: Foreign Key References Across Replication

**Location:** `sales.sales` table

**Current Code:**
```sql
CREATE TABLE IF NOT EXISTS sales.sales (
    sale_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id    UUID REFERENCES privacy.customers(customer_id),  -- ⚠️
    store_id       UUID REFERENCES catalog.store(store_id),
    ...
);
```

**Problem:**
- `privacy.customers` table is NOT replicated to HQ
- FK constraint at HQ will fail
- `customer_id` values won't have corresponding rows

**Impact at HQ:**
```sql
-- At HQ when receiving replicated sales
ERROR:  insert or update on table "sales" violates foreign key constraint
DETAIL:  Key (customer_id)=(abc-123-def) is not present in table "customers".
```

**Solutions:**

**Option 1:** Remove FK constraint (lose referential integrity)
```sql
customer_id UUID  -- No REFERENCES clause
```

**Option 2:** Make FK deferrable and not validated
```sql
customer_id UUID REFERENCES privacy.customers(customer_id) DEFERRABLE INITIALLY DEFERRED
```

**Option 3:** Create dummy customers table at HQ
```sql
CREATE TABLE hq.customer_ids (customer_id UUID PRIMARY KEY);
-- Populate from sales automatically
```

**Recommended:** Option 1 for replicated tables

---

### 🔴 ERROR 8: Missing Schema at HQ for Replicated Tables

**Location:** `hq/01-create.sql`

**Current Code:**
```sql
CREATE TABLE IF NOT EXISTS hq.sales (...)
CREATE TABLE IF NOT EXISTS hq.store (...)
CREATE TABLE IF NOT EXISTS hq.inventory (...)
```

**Problem:**
Store publications publish from:
- `sales.sales` (not `hq.sales`)
- `catalog.store` (not `hq.store`)
- `stock.inventory` (not `hq.inventory`)

**PostgreSQL logical replication behavior:**
- Tables must have same name at publisher and subscriber
- Or use table name mapping (not configured here)

**Impact:**
- ❌ Replication won't work
- ❌ Tables aren't matched correctly

**Should Be at HQ:**
```sql
CREATE SCHEMA IF NOT EXISTS sales;
CREATE SCHEMA IF NOT EXISTS catalog;
CREATE SCHEMA IF NOT EXISTS stock;

CREATE TABLE catalog.store (...);  -- Match publisher schema
CREATE TABLE sales.sales (...);
CREATE TABLE stock.inventory (...);
```

**Alternative:** Keep `hq.*` schema but use column mapping:
```sql
CREATE SUBSCRIPTION sub_sales_a
    CONNECTION '...'
    PUBLICATION pub_sales
    WITH (copy_data = true)
    MAP (sales.sales TO hq.sales);  -- Not standard PostgreSQL!
```
Note: Column mapping requires extensions or newer PostgreSQL features.

---

### 🔴 ERROR 9: Circular Dependency Risk

**Dependency Chain:**
1. `sales.sales` → FK to `catalog.store`
2. `catalog.store` → FK to... (none, but needs to exist first)
3. `catalog.product` subscribed from HQ
4. `hq.product` → references `store_id` (INT, not FK)

**Initialization Order Problem:**
```sql
-- Step 1: Create subscription to products
CREATE SUBSCRIPTION sub_product ...;  -- Needs HQ to be running

-- Step 2: Insert store data
INSERT INTO catalog.store ...;  -- But HQ needs this!

-- Step 3: Create publication for stores
CREATE PUBLICATION pub_stores FOR TABLE catalog.store;

-- Step 4: HQ subscribes to stores
CREATE SUBSCRIPTION sub_store_a ...;  -- Tries to copy existing data
```

**Problem:** Chicken-and-egg with initial data copy

**Solution:** Use `copy_data = false` for initial setup:
```sql
CREATE SUBSCRIPTION sub_store_a
    CONNECTION '...'
    PUBLICATION pub_stores
    WITH (copy_data = false, create_slot = true, enabled = true);

-- Then manually sync initial data
-- Then ALTER SUBSCRIPTION sub_store_a ENABLE;
```

---

### 🔴 ERROR 10: No Initial Store Data Coordination

**Problem:**
- `catalog.store` needs initial data
- `sales.sales` has FK to `catalog.store`
- Which comes first?

**Current State:**
- No store data in `01-create.sql`
- `02-data.sql` has wrong schema names
- FK violations will occur

**Proper Initialization Sequence:**
```sql
-- 1. Create all schemas
-- 2. Create all tables WITHOUT subscriptions
-- 3. Insert initial reference data (stores, products)
-- 4. Create publications
-- 5. Create subscriptions with copy_data = false
-- 6. Manually sync initial data if needed
-- 7. Enable subscriptions
```

---

## 5. ADDITIONAL CONCERNS

### Security Weaknesses

#### 1. Hardcoded Passwords
```sql
CONNECTION '... password=hq_password'
```

**Risk:**
- ✗ Passwords visible in SQL files
- ✗ Committed to version control
- ✗ Visible in `pg_stat_replication`
- ✗ Difficult to rotate

**Solution:**
- Use `.pgpass` file
- Environment variables
- Secret management systems (Vault, AWS Secrets Manager)

#### 2. No SSL/TLS for Replication Connections
```sql
CONNECTION 'host=pg-store-a port=5432 ...'  -- Plain text!
```

**Risk:**
- ✗ Data transmitted unencrypted
- ✗ Credentials visible on network
- ✗ Man-in-the-middle attacks

**Solution:**
```sql
CONNECTION 'host=pg-store-a port=5432 sslmode=require sslcert=... sslkey=...'
```

#### 3. Superuser Postgres Used
```yaml
environment:
  POSTGRES_PASSWORD: postgres  # Default superuser
```

**Risk:**
- ✗ Over-privileged operations
- ✗ Audit trail unclear
- ✗ Harder to implement least privilege

**Solution:**
- Create dedicated users per function
- Use `pg_hba.conf` restrictions
- Principle of least privilege

#### 4. No pg_hba.conf Restrictions
**Current:** Default PostgreSQL access control

**Risk:**
- ✗ Any user can connect from anywhere (within Docker network)
- ✗ No IP allowlisting
- ✗ No connection limits

**Solution:**
```conf
# pg_hba.conf
host    postgres    store_a_sub    pg-store-a/32    md5
host    postgres    store_b_sub    pg-store-b/32    md5
host    postgres    hq_sub         pg-hq/32         md5
```

### Operational Concerns

#### 1. No Monitoring of Replication Lag
**Needed:**
```sql
-- Check replication lag
SELECT slot_name, 
       pg_size_pretty(pg_wal_lsn_diff(pg_current_wal_lsn(), restart_lsn)) AS lag
FROM pg_replication_slots;

-- Check subscription status
SELECT * FROM pg_stat_subscription;
```

**Recommendations:**
- Set up Prometheus + Grafana
- Alert on lag > 1MB
- Monitor slot activity

#### 2. No Alerting for Slot Failures
**Scenarios to alert on:**
- Replication lag exceeds threshold
- Subscription in error state
- Slot consuming excessive WAL
- Connection failures

**Tools:**
- pg_stat_monitor
- pgBadger
- Custom monitoring scripts

#### 3. No Backup Strategy Defined
**Questions:**
- How to backup distributed system?
- Point-in-time recovery across nodes?
- Consistency across databases?

**Recommendation:**
```bash
# Coordinated backup
pg_dump -h localhost -p 5435 -U postgres postgres > hq_backup.sql
pg_dump -h localhost -p 5433 -U postgres postgres > store_a_backup.sql
pg_dump -h localhost -p 5434 -U postgres postgres > store_b_backup.sql
```

#### 4. No Slot Cleanup Automation
**Problem:** Dead slots accumulate

**Solution:**
```sql
-- Find inactive slots
SELECT slot_name, active FROM pg_replication_slots WHERE NOT active;

-- Drop inactive slots
SELECT pg_drop_replication_slot('dead_slot_name');
```

**Automation:**
```bash
# Cron job to clean up inactive slots > 24 hours old
*/30 * * * * psql -c "SELECT pg_drop_replication_slot(slot_name) 
FROM pg_replication_slots 
WHERE NOT active AND slot_creation_time < NOW() - INTERVAL '24 hours';"
```

#### 5. No Conflict Resolution Procedures
**Needed:**
- Documented conflict resolution strategy
- Runbooks for common conflicts
- Escalation procedures

### Performance Concerns

#### 1. Full Table Copy on Subscription Creation
```sql
WITH (copy_data = true, ...)  -- Can be slow for large tables!
```

**Impact:**
- Large initial data transfer
- Locks on publisher
- Slow startup

**Alternative:**
```sql
WITH (copy_data = false, ...)
-- Then: pg_dump | pg_restore for initial sync
```

#### 2. No Indexes on FK Columns
```sql
customer_id UUID REFERENCES privacy.customers(customer_id)
-- Missing: CREATE INDEX idx_sales_customer ON sales.sales(customer_id);
```

**Impact:**
- Slow FK checks
- Slow joins
- Table scans on queries

**Recommended Indexes:**
```sql
-- Store databases
CREATE INDEX idx_sales_customer ON sales.sales(customer_id);
CREATE INDEX idx_sales_store ON sales.sales(store_id);
CREATE INDEX idx_sales_datetime ON sales.sales(sale_datetime);
CREATE INDEX idx_sale_item_sale ON sales.sale_item(sale_id);
CREATE INDEX idx_sale_item_product ON sales.sale_item(product_id);

-- HQ database
CREATE INDEX idx_hq_sales_store ON hq.sales(store_id);
CREATE INDEX idx_hq_sales_datetime ON hq.sales(sale_datetime);
CREATE INDEX idx_hq_inventory_store ON hq.inventory(store_id);
CREATE INDEX idx_hq_inventory_product ON hq.inventory(product_id);
```

#### 3. No Partitioning for Large Tables
**Candidates for partitioning:**
- `sales.sales` → by `sale_datetime` (monthly/yearly)
- `stock.stock_movement` → by `created_at`

**Benefits:**
- Faster queries (partition pruning)
- Easier data archival
- Better vacuum performance

**Example:**
```sql
CREATE TABLE sales.sales (
    sale_id UUID,
    sale_datetime TIMESTAMPTZ(3) NOT NULL,
    ...
) PARTITION BY RANGE (sale_datetime);

CREATE TABLE sales.sales_2025_01 PARTITION OF sales.sales
    FOR VALUES FROM ('2025-01-01') TO ('2025-02-01');
```

#### 4. No Retention Policy for Old Data
**Questions:**
- Keep sales data forever?
- Archive old transactions?
- GDPR right to erasure?

**Strategy:**
```sql
-- Archive old sales to separate table
CREATE TABLE sales.sales_archive (LIKE sales.sales INCLUDING ALL);

-- Move data older than 7 years
INSERT INTO sales.sales_archive SELECT * FROM sales.sales 
WHERE sale_datetime < NOW() - INTERVAL '7 years';

DELETE FROM sales.sales WHERE sale_datetime < NOW() - INTERVAL '7 years';
```

### Data Quality Concerns

#### 1. No Validation of Replicated Data
**Risks:**
- Silent data corruption
- Inconsistencies between nodes
- No checksum verification

**Solution:**
```sql
-- Periodic reconciliation query
SELECT 
    (SELECT COUNT(*) FROM pg-store-a.sales.sales) +
    (SELECT COUNT(*) FROM pg-store-b.sales.sales) AS store_total,
    (SELECT COUNT(*) FROM pg-hq.hq.sales) AS hq_total,
    CASE WHEN ... THEN 'OK' ELSE 'MISMATCH' END AS status;
```

#### 2. No Checksums or Verification
**Recommendation:**
- Enable PostgreSQL checksums
- Hash important columns
- Version tracking

```sql
ALTER TABLE sales.sales ADD COLUMN row_hash TEXT 
    GENERATED ALWAYS AS (md5(ROW(sale_id, total_net, ...)::TEXT)) STORED;
```

#### 3. No Audit Trail of Changes
**Needed:**
- Who changed what and when?
- Change history for compliance
- Debugging data issues

**Solution:** Implement audit triggers
```sql
CREATE TABLE audit.changes (
    id SERIAL PRIMARY KEY,
    table_name TEXT,
    operation TEXT,
    old_data JSONB,
    new_data JSONB,
    changed_by TEXT,
    changed_at TIMESTAMPTZ DEFAULT NOW()
);
```

#### 4. No Soft Deletes
**Current:** Hard deletes replicate
```sql
DELETE FROM sales.sales WHERE sale_id = '...';
-- This DELETE replicates to HQ, data lost everywhere
```

**Problem:**
- Accidental deletes permanent
- No recovery possible
- Compliance issues

**Solution:** Soft deletes
```sql
ALTER TABLE sales.sales ADD COLUMN deleted_at TIMESTAMPTZ;

-- Instead of DELETE:
UPDATE sales.sales SET deleted_at = NOW() WHERE sale_id = '...';

-- Queries:
SELECT * FROM sales.sales WHERE deleted_at IS NULL;
```

---

## 6. RECOMMENDED FIXES

### Priority 1: Critical (Must Fix for System to Work)

#### Fix 1: Correct Publication Definitions
**Files:** `store-a/01-create.sql`, `store-b/01-create.sql`

```sql
-- Change from:
CREATE PUBLICATION pub_sales FOR TABLE catalog.store;

-- To:
CREATE PUBLICATION pub_sales FOR TABLE sales.sales;
```

#### Fix 2: Correct Schema Names in Data Files
**Files:** `store-a/02-data.sql`, `store-b/02-data.sql`

Replace all:
- `ref.*` → `catalog.*`
- `sec.*` → `privacy.*`
- `core.*` → `sales.*`

#### Fix 3: Fix Docker Hostnames and Ports
**File:** `hq/01-create.sql`, `store-a/01-create.sql`, `store-b/01-create.sql`

```sql
-- Change all subscription connection strings:
host=store-a-server port=5433 → host=pg-store-a port=5432
host=store-b-server port=5434 → host=pg-store-b port=5432
host=sic-sales-multi-pg-hq-1 → host=pg-hq port=5432
```

#### Fix 4: Match Schema Names at HQ
**File:** `hq/01-create.sql`

```sql
-- Add missing schemas
CREATE SCHEMA IF NOT EXISTS catalog;
CREATE SCHEMA IF NOT EXISTS sales;
CREATE SCHEMA IF NOT EXISTS stock;

-- Change table definitions:
CREATE TABLE catalog.store (...);  -- was hq.store
CREATE TABLE sales.sales (...);    -- was hq.sales
CREATE TABLE stock.inventory (...); -- was hq.inventory
```

#### Fix 5: Remove Cross-Replication FK Constraints
**Files:** `store-a/01-create.sql`, `store-b/01-create.sql`

```sql
-- Change from:
customer_id UUID REFERENCES privacy.customers(customer_id),

-- To:
customer_id UUID,  -- No FK, just reference

-- Add comment:
COMMENT ON COLUMN sales.sales.customer_id IS 
    'Reference to privacy.customers. FK not enforced for replication compatibility.';
```

#### Fix 6: Fix Data Insert Statements
**Files:** `store-a/02-data.sql`, `store-b/02-data.sql`

```sql
-- Store A
INSERT INTO catalog.store (code, store_name, city, created_at, updated_at)
VALUES ('A', 'Loja A', 'Lisboa', NOW(), NOW());

INSERT INTO privacy.customers (customer_name, email, address, nif, created_at, updated_at)
VALUES 
    ('Ana Silva', 'ana@example.com', 'Lisboa', '123456789', NOW(), NOW()),
    ('Bruno Costa', 'bruno@example.com', 'Lisboa', '987654321', NOW(), NOW());

-- Need to get product_id from catalog.product first
INSERT INTO sales.sales (channel, currency, customer_id, sale_datetime, sale_number, 
                         status, store_id, total_discount, total_gross, total_net, 
                         total_tax, created_at, updated_at)
SELECT 'loja', 'EUR', c.customer_id, NOW(), 'SALE-001', 'completed',
       s.store_id, 0, 39.80, 39.80, 0, NOW(), NOW()
FROM privacy.customers c, catalog.store s
WHERE c.customer_name = 'Ana Silva' AND s.code = 'A';
```

### Priority 2: High (Security & Stability)

#### Fix 7: Implement Proper Initialization Order
**Create new file:** `00-init-sequence.md`

```markdown
## Database Initialization Sequence

1. Start all Docker containers
2. Run 01-create.sql on all nodes (creates schemas and tables)
3. Create publications on all nodes
4. Insert initial reference data (stores, products)
5. Create subscriptions with copy_data=false
6. Verify connections
7. Enable subscriptions
8. Run 02-data.sql for sample data
```

#### Fix 8: Use Environment Variables for Passwords
**File:** `docker-compose.yml`

```yaml
services:
  pg-store-a:
    environment:
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-postgres}
      REPLICATION_USER: ${STORE_A_REPL_USER:-store_a_sub}
      REPLICATION_PASSWORD: ${STORE_A_REPL_PASSWORD}
```

**File:** `.env` (add to `.gitignore`!)
```bash
POSTGRES_PASSWORD=secure_password_here
STORE_A_REPL_PASSWORD=secure_repl_password_a
STORE_B_REPL_PASSWORD=secure_repl_password_b
HQ_REPL_PASSWORD=secure_hq_password
```

#### Fix 9: Add SSL/TLS Support
**File:** `docker-compose.yml`

```yaml
volumes:
  - ./certs/server.crt:/var/lib/postgresql/server.crt:ro
  - ./certs/server.key:/var/lib/postgresql/server.key:ro
  - ./postgresql.conf:/etc/postgresql/postgresql.conf:ro
command: postgres -c config_file=/etc/postgresql/postgresql.conf
```

**File:** `postgresql.conf`
```conf
ssl = on
ssl_cert_file = '/var/lib/postgresql/server.crt'
ssl_key_file = '/var/lib/postgresql/server.key'
```

**Update connection strings:**
```sql
CONNECTION 'host=pg-store-a port=5432 sslmode=require ...'
```

#### Fix 10: Add Basic Monitoring
**Create file:** `monitoring/check_replication.sql`

```sql
-- Run on HQ to check all subscriptions
SELECT 
    subname,
    pid,
    received_lsn,
    latest_end_lsn,
    latest_end_time,
    CASE 
        WHEN latest_end_time < NOW() - INTERVAL '1 minute' THEN '⚠️  LAGGING'
        ELSE '✓ OK'
    END AS status
FROM pg_stat_subscription;

-- Check replication slots
SELECT 
    slot_name,
    active,
    pg_size_pretty(pg_wal_lsn_diff(pg_current_wal_lsn(), restart_lsn)) AS lag_size
FROM pg_replication_slots;
```

### Priority 3: Medium (Performance & Maintainability)

#### Fix 11: Add Indexes
**Create file:** `03-indexes.sql` (run on each database)

```sql
-- Store databases
CREATE INDEX IF NOT EXISTS idx_sales_customer ON sales.sales(customer_id);
CREATE INDEX IF NOT EXISTS idx_sales_store ON sales.sales(store_id);
CREATE INDEX IF NOT EXISTS idx_sales_datetime ON sales.sales(sale_datetime);
CREATE INDEX IF NOT EXISTS idx_sale_item_sale ON sales.sale_item(sale_id);
CREATE INDEX IF NOT EXISTS idx_sale_item_product ON sales.sale_item(product_id);
CREATE INDEX IF NOT EXISTS idx_payments_sale ON sales.payments(sale_id);
CREATE INDEX IF NOT EXISTS idx_inventory_product ON stock.inventory(product_id);
CREATE INDEX IF NOT EXISTS idx_inventory_store ON stock.inventory(store_id);

-- HQ database
CREATE INDEX IF NOT EXISTS idx_hq_sales_store ON catalog.sales(store_id);
CREATE INDEX IF NOT EXISTS idx_hq_sales_datetime ON catalog.sales(sale_datetime);
CREATE INDEX IF NOT EXISTS idx_hq_inventory_store ON stock.inventory(store_id);
CREATE INDEX IF NOT EXISTS idx_hq_inventory_product ON stock.inventory(product_id);
```

#### Fix 12: Implement Soft Deletes
**Add to all tables that replicate:**

```sql
ALTER TABLE sales.sales ADD COLUMN deleted_at TIMESTAMPTZ;
ALTER TABLE catalog.store ADD COLUMN deleted_at TIMESTAMPTZ;
ALTER TABLE stock.inventory ADD COLUMN deleted_at TIMESTAMPTZ;

-- Create views for active records
CREATE VIEW sales.sales_active AS 
    SELECT * FROM sales.sales WHERE deleted_at IS NULL;

CREATE VIEW catalog.store_active AS 
    SELECT * FROM catalog.store WHERE deleted_at IS NULL;
```

#### Fix 13: Add Data Validation
**Create file:** `04-constraints.sql`

```sql
-- Add check constraints
ALTER TABLE sales.sales 
    ADD CONSTRAINT check_sale_totals 
    CHECK (total_net = total_gross - total_discount);

ALTER TABLE sales.sale_item
    ADD CONSTRAINT check_line_total
    CHECK (line_total = (quantity * unit_price) - discount_amount);

-- Add triggers for validation
CREATE OR REPLACE FUNCTION validate_sale_before_insert()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.sale_datetime > NOW() THEN
        RAISE EXCEPTION 'Sale date cannot be in the future';
    END IF;
    
    IF NEW.total_net < 0 THEN
        RAISE EXCEPTION 'Sale total cannot be negative';
    END IF;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_validate_sale
    BEFORE INSERT OR UPDATE ON sales.sales
    FOR EACH ROW EXECUTE FUNCTION validate_sale_before_insert();
```

#### Fix 14: Add Documentation
**Create file:** `REPLICATION_GUIDE.md`

```markdown
# Replication Management Guide

## Architecture Overview
[Diagram of replication topology]

## Adding a New Store
1. Create new Docker container
2. Run initialization scripts
3. Create publications
4. Add subscription at HQ
5. Verify replication

## Monitoring Replication
```sql
-- Commands to check replication health
```

## Troubleshooting
### Symptom: Replication lag
### Symptom: Subscription error
### Symptom: Slot bloat
```

#### Fix 15: Standardize Naming Conventions
**Apply consistently:**
- Publications: `pub_<entity>` (plural)
- Subscriptions: `sub_<entity>_<location>`
- Schemas: `<purpose>` (singular)
- Tables: `<entity>` (singular)

```sql
-- Standardize Store B
ALTER PUBLICATION pub_store RENAME TO pub_stores;
```

---

## Summary

This project demonstrates a **distributed retail database system** using PostgreSQL logical replication. The architecture is conceptually sound with good separation of concerns and privacy protection, but the current implementation has **multiple critical bugs** that prevent it from functioning.

### Key Strengths
✅ Good schema-based data segregation  
✅ PII protection through privacy schema  
✅ Bidirectional replication design  
✅ UUID-based distributed keys  
✅ Clear separation of HQ and store responsibilities  

### Critical Issues
❌ Wrong publication tables (ERROR 1 & 2)  
❌ Incorrect schema names in data files (ERROR 4)  
❌ Wrong Docker hostnames (ERROR 6)  
❌ Schema mismatch between HQ and stores (ERROR 8)  
❌ FK constraints crossing replication boundaries (ERROR 7)  

### Use Case
This appears to be a **learning/academic project** for a master's course on Dependable Information Systems (SIC - Sistemas Informáticos Confiáveis) at ISEL. It successfully demonstrates:
- Logical replication concepts
- Distributed database architectures
- Data privacy considerations
- Multi-tenant systems

With the fixes outlined in Section 6, this system could become fully functional and serve as a solid foundation for understanding distributed database systems.

---

**Document Version:** 1.0  
**Last Updated:** 9 October 2025  
**Analyzed by:** GitHub Copilot  
**PostgreSQL Version:** 17
