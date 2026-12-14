# System Documentation

## 1. Overview

The Grocery Inventory System is a server-rendered Spring Boot application for small grocery shops. It manages products, suppliers, batch-based stock, expiration dates, sales and reporting, with role-based access and configurable business settings.

Core goals:

- Know what stock is available and what it is worth.
- Track batches and expiry dates to reduce waste.
- Sell stock using FEFO (first-expired, first-out).
- Give owners/admins visibility through a dashboard, reports and notifications.
- Separate administrative actions from day-to-day staff operations and read-only users.

## 2. Technology and Architecture

| Layer | Implementation |
| --- | --- |
| Presentation | Thymeleaf templates, shared CSS (`static/css/app.css`), Chart.js on the dashboard |
| Web | Spring MVC controllers (`Glocery.controllers`) |
| Security | Spring Security form login, BCrypt, CSRF, session management |
| Business logic | Service classes (`Glocery.services`) |
| Persistence | Spring Data JPA repositories + Hibernate |
| Database | MySQL 8.x / MariaDB 10.4+ |
| Cross-cutting | `GlobalModelAdvice` exposes `appSettings`; `DataInitializer` seeds the first admin |

Request flow:

```text
Browser
  -> Spring Security filter chain (authentication, authorization, CSRF)
  -> Controller
  -> Service (validation, transactions, notifications)
  -> Repository
  -> Database
  -> Thymeleaf template
  -> HTML response
```

### Package layout

| Package | Responsibility |
| --- | --- |
| `Glocery.config` | Security-adjacent configuration, admin seeding, global model attributes |
| `Glocery.controllers` | Page and JSON endpoints |
| `Glocery.dto` | API request objects such as `RegistrationRequest` |
| `Glocery.model` | JPA entities |
| `Glocery.repository` | Spring Data queries and report projections |
| `Glocery.security` | `SecurityConfig`, `CustomUserDetailsService` |
| `Glocery.services` | Category, supplier, product, stock, sale, report, notification, settings and user logic |

## 3. Roles and Permissions

| Area | ADMIN | STAFF | USER |
| --- | --- | --- | --- |
| Login, dashboard, read-only pages | Yes | Yes | Yes |
| Category/supplier/product mutations | Yes | Yes | No |
| Stock receiving and sales | Yes | Yes | No |
| Reports and inventory reports | Yes | Yes | Yes |
| Notifications | Yes | Yes | Yes |
| Settings | Yes | No | No |
| User management | Yes | No | No |
| Own profile/password | Yes | Yes | Yes |

Rules are enforced server-side in `SecurityConfig`:

- `/users/**`, `/api/users/**`, `/settings/**` require `ADMIN`.
- `POST` to `/categories/**`, `/suppliers/**`, `/products/**`, `/stock/**`, `/sales/**` requires `ADMIN` or `STAFF`.
- All other pages require authentication.
- `GET /`, `/login`, `/register`, static assets and `POST /api/auth/register` are public.
- Access-denied requests are forwarded to `/access-denied` (GET and POST).
- User status `INACTIVE` is rejected at login with a dedicated message.
- Only one active session per account is allowed.

## 4. Routes

| Method | Path | Purpose | Access |
| --- | --- | --- | --- |
| GET | `/` | Welcome page | Public |
| GET | `/login` | Login page | Public |
| POST | `/login` | Authenticate | Public |
| GET | `/register` | Registration page | Public |
| POST | `/api/auth/register` | JSON registration | Public |
| GET | `/dashboard` | KPI dashboard | Authenticated |
| GET | `/categories` | Category list | Authenticated |
| POST | `/categories` | Create category | ADMIN/STAFF |
| POST | `/categories/{id}/update` | Update category | ADMIN/STAFF |
| POST | `/categories/{id}/delete` | Delete category (guarded) | ADMIN/STAFF |
| GET | `/suppliers` | Supplier list | Authenticated |
| POST | `/suppliers` | Create supplier | ADMIN/STAFF |
| POST | `/suppliers/{id}/update` | Update supplier | ADMIN/STAFF |
| POST | `/suppliers/{id}/delete` | Delete supplier (guarded) | ADMIN/STAFF |
| GET | `/products` | Product list | Authenticated |
| POST | `/products` | Create product | ADMIN/STAFF |
| POST | `/products/{id}/update` | Update product | ADMIN/STAFF |
| POST | `/products/{id}/delete` | Delete product (guarded) | ADMIN/STAFF |
| GET | `/stock` | Stock and batch overview | Authenticated |
| POST | `/stock/receive` | Receive a batch | ADMIN/STAFF |
| GET | `/sales` | Sales list and form | Authenticated |
| POST | `/sales` | Record a sale | ADMIN/STAFF |
| GET | `/reports` | Daily/weekly/monthly/best sellers | Authenticated |
| GET | `/inventory-reports` | Stock valuation and expiry reports | Authenticated |
| GET | `/notifications` | Notification inbox | Authenticated |
| POST | `/notifications/{id}/read` | Mark one as read | Authenticated |
| POST | `/notifications/read-all` | Mark all as read | Authenticated |
| GET | `/settings` | Settings page | ADMIN |
| POST | `/settings/business` | Update business details | ADMIN |
| POST | `/settings/currency` | Update currency | ADMIN |
| POST | `/settings/preferences` | Update thresholds/date format | ADMIN |
| GET | `/profile` | Profile page | Authenticated |
| POST | `/profile` | Update own profile | Authenticated |
| POST | `/profile/password` | Change own password | Authenticated |
| GET | `/users` | User management page | ADMIN |
| POST | `/users` | Create user | ADMIN |
| POST | `/users/{id}/update` | Update user | ADMIN |
| POST | `/users/{id}/toggle` | Enable/disable user | ADMIN |
| POST | `/users/{id}/role` | Change role | ADMIN |
| POST | `/users/{id}/reset-password` | Reset password | ADMIN |
| POST | `/users/{id}/delete` | Delete user | ADMIN |
| GET | `/api/users` | List users (JSON) | ADMIN |
| GET | `/api/users/{id}` | Get user (JSON) | ADMIN |
| DELETE | `/api/users/{id}` | Delete user (JSON) | ADMIN |
| GET/POST | `/access-denied` | Access denied page | Authenticated |
| GET | `/error` | Generic error page | Public |

All state-changing HTML forms include a CSRF token. The JSON registration endpoint is intentionally CSRF-exempt.

## 5. Domain Model

| Table | Key columns | Constraints / relationships |
| --- | --- | --- |
| `users` | `id`, `full_name`, `username`, `email`, `password`, `role`, `status`, `created_at` | Unique `username`, unique `email`; BCrypt password hash |
| `categories` | `id`, `name`, `description`, `status`, `created_at`, `updated_at` | Unique `name` |
| `suppliers` | `id`, `name`, `contact_person`, `phone`, `email`, `address`, `status`, `created_at`, `updated_at` | Supplier name required |
| `products` | `id`, `name`, `sku`, `barcode`, `category_id`, `price`, `status`, `stock_quantity`, `created_at`, `updated_at` | Unique `sku`; FK to `categories`; price precision 12,2 |
| `stock_batches` | `id`, `batch_code`, `product_id`, `supplier_id`, `quantity_received`, `quantity_remaining`, `purchase_price`, `received_at`, `expiration_date`, `note` | Unique `batch_code`; FKs to `products`, `suppliers` |
| `stock_movements` | `id`, `product_id`, `batch_id`, `type`, `quantity`, `movement_date`, `note` | FKs to `products`, `stock_batches` (batch nullable for sales) |
| `sales` | `id`, `sale_code`, `product_id`, `quantity`, `unit_price`, `total_price`, `payment_method`, `sold_at`, `note` | Unique `sale_code`; FK to `products` |
| `notifications` | `id`, `type`, `title`, `message`, `link`, `is_read`, `reference`, `created_at` | Unique `reference` prevents duplicate alerts |
| `system_settings` | `id` (always `1`), business fields, currency fields, thresholds, `date_format`, `updated_at` | Single-row singleton |

Relationships:

```text
categories 1 --- * products
suppliers  1 --- * stock_batches
products   1 --- * stock_batches
products   1 --- * stock_movements
stock_batches 1 --- * stock_movements
products   1 --- * sales
```

## 6. Key Workflows

### 6.1 Registration and authentication

- Public registration accepts JSON at `/api/auth/register`.
- Validation covers required fields, email format, username length and password strength (at least 8 characters, including a letter and a number).
- Duplicate usernames/emails return HTTP 400 with a readable message.
- New accounts are created as `STAFF` / `ACTIVE`; an admin notification is generated.
- Login uses Spring Security form login; disabled accounts are rejected.
- Logout invalidates the session; a second login invalidates the earlier session.

### 6.2 Categories, suppliers and products

- Names and SKUs are unique; duplicate submissions return friendly errors.
- Records use `ACTIVE`/`INACTIVE` status rather than hard deletion when they are in use.
- Delete guards:
  - Category with products cannot be deleted.
  - Product with stock batches, stock movements or sales cannot be deleted.
  - Supplier with stock batches cannot be deleted.

### 6.3 Receiving stock

1. Select product and supplier.
2. Enter quantity, purchase price and optional expiration date/note.
3. Validation rejects quantity `<= 0`, negative price and past expiration dates.
4. A batch code is generated, the batch is stored, a `RECEIVE` stock movement is recorded, and product stock is increased.
5. An expiration notification is created when the batch is expired or within the configured warning window.

### 6.4 Recording sales

1. Select product, quantity and payment method (`CASH`, `CARD`, `MOBILE`; unknown values default to `CASH`).
2. Validation rejects zero/negative quantities and quantities above available stock.
3. Stock is consumed FEFO across batches (earliest expiration first).
4. A sale code is generated, the sale is stored at the product's current selling price, a `SALE` stock movement is recorded, and product stock is reduced.
5. Sale and low-stock notifications are generated; duplicates are suppressed by reference.

### 6.5 Reports and dashboard

- Sales page totals: all-time revenue, units sold, today's sales and revenue.
- Reports: daily, weekly and monthly aggregates plus best-selling products.
- Inventory reports: stock units, selling value (current price × stock), cost value (batch purchase price × remaining), expiry lists.
- Dashboard: KPI cards, 7-day revenue trend, top products by stock, low-stock count, recent sales and inventory summary.

### 6.6 Notifications

| Type | Reference pattern | Trigger |
| --- | --- | --- |
| `REGISTRATION` | `REG:<user id>` | New registration |
| `SALE` | `SALE:<sale code>` | Completed sale |
| `LOW_STOCK` | `LOW:<product id>` | Stock at or below threshold |
| `EXPIRATION` | `EXP:<batch code>` | Batch expired or expiring soon |

The notifications page refreshes system notifications on load. Notifications can be marked read individually or all at once.

### 6.7 Settings

`system_settings` is a singleton (id 1) created with defaults:

| Setting | Default |
| --- | --- |
| Business name | `Grocery Inventory System` |
| Currency | `TZS` / `TSh`, 2 decimals |
| Low-stock threshold | 10 |
| Expiring-soon window | 30 days |
| Date format | `yyyy-MM-dd` |

Changing thresholds affects new low-stock notifications and the expiry report window. Existing notifications remain.

## 7. Validation and Business Rules

- Password: minimum 8 characters, at least one letter and one number; stored with BCrypt.
- Email: standard email format; unique per user.
- Quantity: must be greater than zero for receiving and sales.
- Money: `BigDecimal` with scale 2; negative purchase prices rejected.
- Expiration: receiving a batch in the past is rejected.
- FEFO: batches ordered by expiration date (nulls handled by the repository query).
- Stock consistency: product stock equals the sum of remaining batch quantities when all stock is batch-tracked.
- Delete guards prevent losing history.

## 8. Security Controls

- Passwords hashed with BCrypt.
- CSRF protection on all HTML forms.
- Session fixation protection (`migrateSession`).
- Maximum one session per user.
- Session cookie: HTTP-only, `SameSite=Lax`, 30-minute timeout.
- Role checks at URL level and admin-only routes.
- Custom access-denied and error pages; stack traces and exception messages are not exposed.
- No secrets are stored in source control; database credentials live in configuration/environment.

## 9. UI/UX

- Consistent sidebar navigation with inline SVG icons keyed by route.
- Responsive KPI grid, tables and forms.
- Flash messages for success/error feedback.
- Settings and My Profile links in the sidebar; Settings is shown only to admins.
- Dashboard charts use Chart.js from a CDN; when offline, pages still render without charts.

## 10. Testing and Maintenance

- `scripts/e2e-test.ps1`: 63 automated checks covering authentication, registration, CRUD, stock/expiry, FEFO sales, reports, delete guards and cleanup.
- `database/health-check.sql`: row counts, referential integrity, stock consistency and settings checks.
- `database/indexes.sql`: idempotent performance indexes.
- `scripts/backup.ps1` / `scripts/restore.ps1`: mysqldump-based backup and restore with a scratch-database workflow.
- See `docs/TEST_REPORT.md`, `docs/DATABASE_REVIEW.md` and `docs/DEMO.md`.

## 11. Known Limitations

- One product per sale (no multi-line shopping cart or invoice).
- Single warehouse/location; no transfers between locations.
- Barcode is stored but no scanner or barcode printing integration.
- Expiry status badges in the stock table use a fixed 30-day constant; notification/report thresholds use `system_settings.expiringSoonDays`. Change both consistently if the warning window is customized.
- Read-only `USER` accounts still see action forms, but server-side authorization blocks mutations.
- Chart.js requires CDN access; there is no bundled offline copy.
- No email/SMS delivery or scheduled background notification job; notifications are refreshed on page access.
- No PDF/Excel export, pagination for very large tables, or audit log beyond stock movements.
- Development configuration uses `ddl-auto=update` and SQL logging.

## 12. Possible Future Enhancements

- Multi-line sales, invoices and receipts.
- Purchase orders and supplier returns.
- Stock adjustments with reasons and full audit trail.
- Barcode scanning and label printing.
- Scheduled notification jobs and email/SMS channels.
- Export to PDF/Excel and advanced analytics.
- Multi-location inventory and user-defined roles/permissions.
- Offline caching of Chart.js and other static assets.
