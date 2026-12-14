# Test Report

Date: 2026-12-12 (re-verified 2026-12-13)

Application: Grocery Inventory System (`http://localhost:8081`)
Database: MariaDB 10.4.32 (`glocery_inventory_db`)
Test script: `scripts/e2e-test.ps1`
Final result: **TOTAL=63 PASSED=63 FAILED=0**

## 0. Re-verification (2026-12-13)

The full suite was re-run during finalization with the same outcome:

- `scripts/e2e-test.ps1`: `TOTAL=63 PASSED=63 FAILED=0`.
- `.\mvnw.cmd test`: `Tests run: 1, Failures: 0, Errors: 0` (context loads).
- `database/health-check.sql`: 0 referential-integrity or stock-consistency issues; settings = 1 row.
- `database/indexes.sql`: all expected performance indexes present.
- `scripts/backup.ps1`: backup produced (12,648 bytes).
- `scripts/restore.ps1`: restore into scratch database `glocery_restore_test` matched source row counts; scratch database dropped afterward.

## 1. Scope

The end-to-end suite exercises the application over HTTP with a single PowerShell session per user, extracting CSRF tokens from rendered forms. Database assertions use the `mysql` client.

Covered areas:

- Authentication and session handling.
- Public registration and validation.
- Category, supplier and product CRUD.
- Duplicate handling and safe-delete guards.
- Stock receiving, validation and batch tracking.
- Expiry tracking and notifications.
- FEFO sales, stock reduction and low-stock notifications.
- Sales, inventory and dashboard reporting.
- Cleanup and restoration of the demo database baseline.

## 2. Results by Module

| Module | Checks | Passed |
| --- | ---: | ---: |
| Authentication | 4 | 4 |
| Registration and validation | 8 | 8 |
| CRUD (categories, suppliers, products) | 10 | 10 |
| Stock and expiration | 12 | 12 |
| Sales, FEFO and reports | 22 | 22 |
| Delete guards | 2 | 2 |
| Cleanup and baseline | 5 | 5 |
| **Total** | **63** | **63** |

## 3. Key Verifications

### Authentication
- Invalid password is rejected with the expected message.
- Admin login succeeds and renders the dashboard.
- Logout returns to the login page and the dashboard is no longer accessible.

### Registration
- Valid JSON registration returns HTTP 201, creates a `STAFF`/`ACTIVE` user, and allows login.
- Duplicate username returns HTTP 400 `Username already exists`.
- Duplicate email returns HTTP 400 `Email already exists`.
- Weak password returns HTTP 400 with the password-strength message.
- Invalid email returns HTTP 400 `Enter a valid email`.
- Registration validates without exposing server stack traces.

### CRUD
- Category create, update and duplicate rejection.
- Supplier create and delete (when unused).
- Product create, price update, duplicate SKU rejection and delete (when unused).
- Category deletion is blocked while products reference it.

### Stock and expiration
- Two batches received: 20 units at 8.00 and 30 units at 6.00.
- Inventory shows 50 units, cost value `340.00` and selling value `750.00`.
- Past expiration, negative purchase price and zero quantity are rejected.
- An expired batch inserted for the test appears in inventory reports and generates a notification.
- Removing the test batch restores the expected stock.

### Sales, FEFO and reports
- Sale 1: 8 units at 15.00 = `120.00`; stock 50 -> 42.
- Sale 2: 15 units at 15.00 = `225.00`; stock 42 -> 27.
- FEFO consumes the near-expiry batch first (20 -> 0), then the far batch (30 -> 27).
- Sales page: total revenue `345.00`, 23 units, 2 sales today.
- Reports: total revenue `345.00`, best-seller product visible.
- Dashboard: today's revenue `345.00`, 23 units sold, inventory cost value `162.00`, selling value `405.00`.
- Overselling (`100` units) is blocked with `Not enough stock. Available: 27` and creates no sale.
- Zero-quantity sales are blocked.
- Sale of 18 units drops stock to 9 and creates a low-stock notification.
- Dashboard reflects the low-stock product.

### Delete guards
- Product with batches/sales cannot be deleted.
- Supplier with batches cannot be deleted.

### Cleanup
- Products, suppliers, sales, batches, movements and notifications return to zero.
- Users return to the pre-test count (3).
- Test notifications are removed.

## 4. Fixes Applied During Stage 25

| Issue | Fix |
| --- | --- |
| Registration errors were not returning clean 400 responses | `AuthController` now uses `UserService.createUser` with `STAFF`/`ACTIVE`, handles duplicate and validation exceptions, and returns field-level validation messages |
| Missing delete-guard support | Added `existsBy...` repository methods; product and supplier deletion now return friendly errors when history exists |
| Duplicate registration handling | Duplicate username/email return HTTP 400 with clear messages |
| Access-denied redirect for denied POST requests | `/access-denied` now accepts GET and POST (Stage 24 fix, re-verified) |

## 5. Database and Operational Checks

- `database/health-check.sql`: all referential-integrity and stock-consistency checks returned zero issues.
- `database/indexes.sql`: additional indexes applied and verified in `information_schema.STATISTICS`.
- `scripts/backup.ps1`: backup completed (12,289 bytes).
- `scripts/restore.ps1`: restore into a scratch database matched the source row counts; scratch database removed afterward.
- Application logs: no unexpected `ERROR` entries during the final run. Expected `WARN` entries appear for handled validation/method-resolution cases and for a transient devtools recompile.

## 6. Residual Risks and Notes

- The end-to-end script assumes a clean demo database (no pre-existing products or sales) because several report assertions use fixed totals.
- Read-only `USER` accounts still render action forms; unauthorized POSTs are rejected server-side.
- Expiry badges in the stock table use a fixed 30-day constant, while notifications and reports use `system_settings.expiringSoonDays`. Align both if the warning window is customized.
- Chart.js is loaded from a CDN; charts are disabled offline but the application remains usable.
- The default development database account is `root` with an empty password. This must be changed for shared or production use.

## 7. Reproduce

```powershell
# App must be running on http://localhost:8081
powershell -ExecutionPolicy Bypass -File scripts\e2e-test.ps1
```

The script exits with code 1 if any check fails and prints the failed checks at the end.
