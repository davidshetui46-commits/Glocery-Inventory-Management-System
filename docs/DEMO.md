# Final Demonstration Guide

This guide shows how to demonstrate the completed system. Use the automated end-to-end demo for a fast, repeatable proof, or follow the manual walkthrough for a guided presentation.

## 1. Preparation

1. Start the database (MySQL/MariaDB).
2. Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

3. Confirm <http://localhost:8081> loads.
4. Log in as `admin` / `Admin@123`.
5. For a repeatable demo, take a backup first:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1
```

The automated demo expects no products or sales in the database.

## 2. Automated Demo (recommended)

With the application running and a clean demo database:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-test.ps1
```

The script demonstrates and verifies:

- Invalid and valid login, logout and session blocking.
- Public registration (valid and invalid cases) and staff login.
- Category, supplier and product CRUD, duplicate checks and unused-record deletion.
- Blocked category deletion while in use.
- Stock receiving in two batches, validation failures and inventory valuation.
- Expired batch handling and notification generation.
- Two sales, FEFO batch consumption, stock reduction and reporting totals.
- Oversell and zero-quantity rejection.
- Low-stock notification.
- Product/supplier delete guards.
- Full cleanup back to the demo baseline.

Expected final line:

```text
TOTAL=63 PASSED=63 FAILED=0
```

Optional supporting checks:

```powershell
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
& $mysql -u root -p glocery_inventory_db < database/health-check.sql
```

## 3. Manual Walkthrough (about 10-15 minutes)

### Step 1: Dashboard

- Log in as admin.
- Point out the KPI cards, 7-day trend chart, top-stock chart, recent sales and inventory summary.
- With a fresh database the values are zero/empty, which is expected.

### Step 2: Settings

1. Open **Settings**.
2. Set a business name, currency and low-stock threshold (for example 10).
3. Save each section.
4. Refresh the dashboard/sidebar to show the updated business/currency display.

### Step 3: Categories, suppliers and products

1. **Categories** -> create `Beverages`.
2. Try creating `Beverages` again; show the duplicate-name error.
3. **Suppliers** -> create `Demo Supplier` with contact details.
4. **Products** -> create `Demo Soda`, SKU `DEMO-SODA`, category `Beverages`, price `2.00`.
5. Try creating the same SKU again; show the duplicate-SKU error.

### Step 4: Receive stock

1. **Stock** -> receive:
   - Product `Demo Soda`, supplier `Demo Supplier`.
   - Quantity `10`, purchase price `1.20`, expiration date 10 days from today.
2. Receive a second batch:
   - Quantity `20`, purchase price `1.00`, expiration date about 200 days from today.
3. Show stock is `30`.
4. Open **Inventory Reports**; show:
   - Selling value `60.00` (30 x 2.00).
   - Cost value `32.00` (10 x 1.20 + 20 x 1.00).
5. Show expiry information and the expiring-soon notification for the near-expiry batch.

Optional validation demo: attempt to receive stock with a past expiration date, negative price or zero quantity; show friendly errors.

### Step 5: Record sales (FEFO)

1. **Sales** -> sell `5` units, payment `CASH`.
   - Revenue `10.00`; stock becomes `25`.
2. Sell `10` units, payment `MOBILE`.
   - Revenue `20.00`; total revenue `30.00`; stock becomes `15`.
3. Open **Stock** and show the near-expiry batch is now empty (FEFO consumed it first), while the far batch has `15` remaining.
4. Open **Reports**; show today's revenue `30.00`, units sold `15`, and the best-selling product.
5. Open **Sales**; show both transactions and the total.
6. Open **Dashboard**; show today's revenue, units sold and inventory values (`15.00` cost, `30.00` selling).

Optional validation demo: attempt to sell `100` units; show `Not enough stock` and confirm no sale is created.

### Step 6: Low-stock notification

1. Sell `6` more units.
2. Stock becomes `9`, which is at or below the threshold of 10.
3. Open **Notifications**; show the low-stock alert.
4. Open the dashboard; show the low-stock count updated.

### Step 7: Delete guards

1. Try deleting `Demo Soda`; show the message that products with stock/sales history cannot be deleted.
2. Try deleting `Demo Supplier`; show the message that suppliers with stock batches cannot be deleted.
3. Explain that records should be set to `INACTIVE` instead.

### Step 8: Roles and security

1. Log out and register a new account through **Register** (it becomes `STAFF`).
2. Log in as the new staff user.
3. Show that operational pages work but **Settings** and **Users** are not accessible (ADMIN-only).
4. As admin, open **Users** and change the new account to `USER`.
5. Log in as that user and show read-only access: pages load, but submitting a mutation redirects to **Access Denied**.
6. Optionally show that a disabled account cannot log in.

### Step 9: Profile and password

1. Open **My Profile**.
2. Update the full name/email and save.
3. Change the password and log in with the new password.
4. Restore the admin password if this is a shared demo environment.

### Step 10: Backup and restore

1. Create a backup:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1
```

2. Show the file in `backups/`.
3. Restore it into a scratch database to prove recoverability:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1 `
  -Database glocery_restore_test `
  -BackupFile backups\<your-backup>.sql `
  -Force
```

4. Show that row counts match, then drop the scratch database.
5. Explain the restore prompt safety and `-Force` for automation.

## 4. Demonstration Summary

| Area | What to show |
| --- | --- |
| Authentication | Login/logout, disabled accounts, session rules |
| Registration | STAFF creation, validation and duplicate handling |
| Master data | Categories, suppliers, products, duplicate checks |
| Stock | Batch receiving, validation, stock and valuation |
| Expiry | Statuses, expiring-soon notifications |
| Sales | FEFO, payments, stock reduction, totals |
| Reports | Sales aggregates, best sellers, inventory values |
| Notifications | Low stock and expiry alerts, mark read |
| Security | Role restrictions, access-denied page |
| Administration | Settings, user management, profile/password |
| Operations | Health check, indexes, backup/restore |

## 5. Cleanup After a Manual Demo

The UI intentionally does not hard-delete transaction history. For a repeatable demo, restore the pre-demo backup:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1 -BackupFile backups\<pre-demo-backup>.sql -Force
```

Alternatively, run the automated test script (it cleans up its own data) or remove demo data with SQL in dependency order:

```sql
DELETE FROM notifications;
DELETE FROM sales;
DELETE FROM stock_movements;
DELETE FROM stock_batches;
DELETE FROM products;
DELETE FROM categories;
DELETE FROM suppliers;
```

Delete demo users from **Users** in the UI. Settings changes can be reverted manually or by restoring the backup.
