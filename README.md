# Grocery Inventory System

A web-based grocery inventory management system built with Spring Boot, Thymeleaf and MySQL/MariaDB. It covers stock received in batches, expiry tracking, FEFO sales, reports, notifications, user roles, and system settings.

## Features

- Authentication with BCrypt passwords, CSRF protection, session fixation protection and single-session enforcement.
- Role-based access control: `ADMIN`, `STAFF` and `USER`.
- Dashboard with KPI cards, 7-day sales trend, top-stock chart, low-stock alerts and recent sales.
- Category, supplier and product management with duplicate checks and safe-delete guards.
- Batch-based stock receiving with purchase price, expiration date and notes.
- Automatic expiry status (expired / expiring soon / OK) and notification generation.
- Sales with FEFO (first-expired, first-out) batch consumption and payment methods (`CASH`, `CARD`, `MOBILE`).
- Sales reports (daily, weekly, monthly, best sellers), inventory reports and valuation.
- Notifications for low stock, expiration, sales and new registrations.
- System settings (business details, currency, low-stock and expiry thresholds, date format).
- User profile and password management, plus admin user management.
- Backup/restore scripts, database health-check script and automated end-to-end tests.

## Tech Stack

| Layer     | Technology                                                   |
| --------- | ------------------------------------------------------------ |
| Language  | Java 21 (runs on JDK 21+)                                    |
| Framework | Spring Boot 4.0.10 (Web MVC, Security, Data JPA, Validation) |
| View      | Thymeleaf + Thymeleaf Spring Security extras                 |
| Database  | MySQL 8.x or MariaDB 10.4+                                   |
| Build     | Maven Wrapper (`mvnw`, `mvnw.cmd`)                       |
| Charts    | Chart.js 4 (CDN)                                             |

## Prerequisites

- JDK 21 or newer (`java -version`).
- MySQL 8.x or MariaDB 10.4+ running on `localhost:3306`.
- Network access for the Chart.js CDN (charts are hidden/disabled when offline; the rest of the app still works).

## Quick Start (Windows PowerShell)

1. Create the database:

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS glocery_inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

2. Check the database settings in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/glocery_inventory_db
spring.datasource.username=root
spring.datasource.password=
server.port=8081
```

3. Run the application:

```powershell
.\mvnw.cmd spring-boot:run
```

4. Open [http://localhost:8081](http://localhost:8081) and log in.

Default administrator (created automatically when no ADMIN user exists):

| Username  | Password      |
| --------- | ------------- |
| `admin` | `Admin@123` |

Change the password immediately after the first login (`My Profile` -> change password).

On Linux/macOS use `./mvnw spring-boot:run` (run `chmod +x mvnw` once if needed).

## Roles

| Capability                                           | ADMIN | STAFF | USER            |
| ---------------------------------------------------- | ----- | ----- | --------------- |
| Dashboard, reports, inventory view                   | Yes   | Yes   | Yes (read-only) |
| Create/update/delete categories, suppliers, products | Yes   | Yes   | No              |
| Receive stock, record sales                          | Yes   | Yes   | No              |
| Settings                                             | Yes   | No    | No              |
| User management                                      | Yes   | No    | No              |
| Profile and password                                 | Yes   | Yes   | Yes             |

Users who register through the public form are created as `STAFF` with `ACTIVE` status. A `USER` cannot perform mutations (server-side enforcement); read-only pages remain accessible.

## Project Structure

```text
glocery-inventory/
├── src/main/java/Glocery/
│   ├── config/          Spring configuration, data initializer, global model advice
│   ├── controllers/     MVC and JSON controllers
│   ├── dto/             Registration request DTO
│   ├── model/           JPA entities
│   ├── repository/      Spring Data repositories
│   ├── security/        Security configuration and user details service
│   └── services/        Business logic
├── src/main/resources/
│   ├── application.properties
│   ├── static/css/app.css
│   └── templates/       Thymeleaf pages
├── database/            health-check.sql, indexes.sql
├── scripts/             backup.ps1, restore.ps1, e2e-test.ps1
├── docs/                installation, documentation, database review, testing, demo
├── backups/             local backup output (git-ignored)
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md
```

## Database Maintenance

Run from the project root. `mysql.exe`/`mysqldump.exe` are detected automatically from common MySQL installation folders; override with `-MysqlBinDir` if needed.

Health check (read-only):

```powershell
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
& $mysql -u root -p glocery_inventory_db < database/health-check.sql
```

Optional performance indexes (idempotent):

```powershell
& $mysql -u root -p glocery_inventory_db < database/indexes.sql
```

Backup:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1
```

Restore (prompts for confirmation; add `-Force` for automation):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1 -BackupFile backups\glocery_inventory_db_YYYYMMDD_HHmmss.sql
```

## Testing

The end-to-end script covers authentication, registration, CRUD, stock/expiry handling, FEFO sales, reports, delete guards and cleanup. It assumes the app is running and the demo database has no products or sales.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-test.ps1
```

Expected result: `TOTAL=63 PASSED=63 FAILED=0`. The script cleans up all test data and exits non-zero on failure.

## Documentation

- [Installation guide](docs/INSTALLATION.md)
- [System documentation](docs/DOCUMENTATION.md)
- [Database review](docs/DATABASE_REVIEW.md)
- [Test report](docs/TEST_REPORT.md)
- [Demo guide](docs/DEMO.md)

## Troubleshooting

- **Port 8081 already in use**: stop the previous instance or change `server.port`.
- **Database connection refused**: verify MySQL/MariaDB is running on port 3306 and the credentials in `application.properties`.
- **Login fails after database changes**: confirm an `ADMIN` user exists; `DataInitializer` only creates the default admin when no ADMIN user exists.
- **Devtools restart errors during compilation**: wait for compilation to finish; partial `target/classes` can briefly break the context. Restart with `.\mvnw.cmd spring-boot:run` if needed.
- **Charts missing**: the Chart.js CDN is blocked/offline. The application remains functional.
- **MySQL client not found**: pass `-MysqlBinDir "C:\Program Files\MySQL\MySQL Server 8.0\bin"` to the scripts.

## Security Notes

- The default configuration uses the MySQL `root` account with an empty password for local development. Create a dedicated database user and set a password for any shared or production deployment.
- Set `server.servlet.session.cookie.secure=true` and serve over HTTPS in production.
- Disable SQL logging (`spring.jpa.show-sql=false`) in production.
- Replace `spring.jpa.hibernate.ddl-auto=update` with `validate` after the schema is stable.
- Change the default admin password immediately after installation.
- 

## System Screenshots

### Welcome Page

![Welcome Page](screenshots/welcome-page.png)

### Login Page

![Login Page](screenshots/login-page.png)

### Dashboard

![Dashboard](screenshots/dashboard.png)

### Product Management

![Product Management](screenshots/product-management.png)
