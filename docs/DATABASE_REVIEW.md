# Database Review

Review date: 2026-12-12

Database: `glocery_inventory_db`
Server: MariaDB 10.4.32 (MySQL-compatible, accessed with MySQL 8.0 client tools)
Schema: Hibernate-managed (`spring.jpa.hibernate.ddl-auto=update`)
Character set / collation: `utf8mb4` / `utf8mb4_general_ci`
Storage engine: InnoDB (all tables)

## 1. Table Inventory

| Table | Rows after cleanup | Purpose |
| --- | ---: | --- |
| `users` | 3 | Accounts, roles, status, BCrypt hashes |
| `categories` | 0 | Product categories |
| `suppliers` | 0 | Suppliers |
| `products` | 0 | Sellable items, price, current stock |
| `stock_batches` | 0 | Received batches, remaining quantity, purchase price, expiry |
| `stock_movements` | 0 | Receive/sale movement history |
| `sales` | 0 | Completed sales |
| `notifications` | 0 | Low-stock/expiry/sale/registration alerts |
| `system_settings` | 1 | Singleton business/currency/preferences row (id = 1) |

The three remaining users are the administrator and two established test/demo accounts. All transactional data (categories, suppliers, products, batches, movements, sales, notifications) was cleaned to zero.

## 2. Keys and Relationships

Primary keys: identity `id` on every table; `system_settings.id` is fixed to 1.

Unique constraints:

- `users.username`, `users.email`
- `categories.name`
- `products.sku`
- `stock_batches.batch_code`
- `sales.sale_code`
- `notifications.reference` (duplicate-alert suppression)
- `system_settings.PRIMARY` singleton

Foreign keys:

| Table | Column | References |
| --- | --- | --- |
| `products` | `category_id` | `categories.id` |
| `stock_batches` | `product_id` | `products.id` |
| `stock_batches` | `supplier_id` | `suppliers.id` |
| `stock_movements` | `product_id` | `products.id` |
| `stock_movements` | `batch_id` | `stock_batches.id` |
| `sales` | `product_id` | `products.id` |

All foreign keys reference existing columns; foreign-key columns are indexed automatically by MariaDB.

## 3. Referential Integrity Checks

Run with `database/health-check.sql`:

| Check | Result |
| --- | ---: |
| Products without category | 0 |
| Sales without product | 0 |
| Stock batches without product | 0 |
| Stock batches without supplier | 0 |
| Stock movements without product | 0 |
| Stock movements without batch (when batch_id is set) | 0 |
| Settings singleton rows | 1 |
| Stock consistency mismatches (`products.stock_quantity` vs sum of remaining batches) | 0 |

No orphaned rows or stock inconsistencies were found.

## 4. Index Review and Improvements

Hibernate created the primary keys, unique keys and foreign-key indexes. Reporting and expiry queries benefit from additional indexes, applied idempotently with `database/indexes.sql`:

| Table | Index | Columns | Purpose |
| --- | --- | --- | --- |
| `sales` | `idx_sales_sold_at` | `sold_at` | Daily/weekly/monthly reports, today totals |
| `stock_batches` | `idx_batches_expiry` | `expiration_date, quantity_remaining` | Expired/expiring queries, FEFO |
| `stock_batches` | `idx_batches_received_at` | `received_at` | Ordered batch lists |
| `stock_movements` | `idx_movements_date` | `movement_date` | Recent movement lists |
| `notifications` | `idx_notifications_read_created` | `is_read, created_at` | Unread lists and counts |
| `notifications` | `idx_notifications_created_at` | `created_at` | Newest-first inbox |
| `products` | `idx_products_stock_qty` | `stock_quantity` | Low-stock filtering |
| `products` | `idx_products_status` | `status` | Active/inactive lists |
| `products` | `idx_products_created_at` | `created_at` | Newest-first lists |
| `categories` | `idx_categories_created_at` | `created_at` | Newest-first lists |
| `suppliers` | `idx_suppliers_created_at` | `created_at` | Newest-first lists |
| `users` | `idx_users_role_status` | `role, status` | Role/status filtering |

The index script is safe to re-run; it checks `information_schema.STATISTICS` before creating each index.

## 5. Data Cleanup

- Removed the leftover test category `Cat_77cda3` (no products referenced it).
- Confirmed zero products, suppliers, sales, batches, movements and notifications after the final end-to-end test run.
- Confirmed the settings row retains intended defaults:

| Setting | Value |
| --- | --- |
| Business name | `Grocery Inventory System` |
| Currency | `TZS` / `TSh` / 2 decimals |
| Low-stock threshold | 10 |
| Expiring-soon days | 30 |
| Date format | `yyyy-MM-dd` |

Auto-increment counters are higher than the current row counts because of prior test data; this is cosmetic and does not affect correctness.

## 6. Backup and Restore Verification

- `scripts/backup.ps1` produced `backups/glocery_inventory_db_20261212_181415.sql` (12,289 bytes) using `mysqldump --single-transaction --routines --triggers`.
- `scripts/restore.ps1` restored the dump into a scratch database `glocery_restore_test` and reported matching row counts (`users=3`, `products=0`, `system_settings=1`).
- The scratch database was dropped after verification.
- The restore script creates the target database if missing and replaces tables present in the dump.

## 7. Recommendations

1. Use a dedicated database account with a strong password instead of `root`/empty password.
2. Keep scheduled backups and periodically verify restores into a scratch database.
3. After the schema stabilizes, switch `ddl-auto` to `validate` and manage future changes with explicit migrations.
4. Run `database/health-check.sql` after data imports or maintenance.
5. Monitor table growth for `stock_movements` and `notifications`; archive older rows if the system runs for years.
6. Keep the additional indexes unless storage constraints outweigh reporting performance needs.
