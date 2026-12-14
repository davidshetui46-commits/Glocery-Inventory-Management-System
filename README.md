# Grocery Inventory System

## Project Description
A web-based grocery inventory management system built with Spring Boot, Thymeleaf, and MySQL/MariaDB. It supports batch-based stock receiving, expiry tracking, FEFO sales, reports, notifications, user roles, and system settings for day-to-day grocery operations.

## Main Features
- Authentication with BCrypt passwords, CSRF protection, session fixation protection, and single-session enforcement.
- Role-based access control: `ADMIN`, `STAFF`, and `USER`.
- Dashboard with KPI cards, 7-day sales trend, top-stock chart, low-stock alerts, and recent sales.
- Category, supplier, and product management with duplicate checks and safe-delete guards.
- Batch-based stock receiving with purchase price, expiration date, and notes.
- Automatic expiry status (expired / expiring soon / OK) and notification generation.
- Sales with FEFO (first-expired, first-out) batch consumption and payment methods (`CASH`, `CARD`, `MOBILE`).
- Sales reports (daily, weekly, monthly, best sellers), inventory reports, and valuation.
- Notifications for low stock, expiration, sales, and new registrations.
- System settings (business details, currency, low-stock/expiry thresholds, date format).
- User profile and password management, plus admin user management.
- Backup/restore scripts, database health-check script, and automated end-to-end tests.

## Technologies Used
| Layer     | Technology                                                   |
| --------- | ------------------------------------------------------------ |
| Language  | Java 21 (runs on JDK 21+)                                    |
| Framework | Spring Boot 4.0.10 (Web MVC, Security, Data JPA, Validation) |
| View      | Thymeleaf + Thymeleaf Spring Security extras                 |
| Database  | MySQL 8.x or MariaDB 10.4+                                   |
| Build     | Maven Wrapper (`mvnw`, `mvnw.cmd`)                           |
| Charts    | Chart.js 4 (CDN)                                             |

## User Roles

### ADMIN
- Manage system users.
- Manage products, categories, and suppliers.
- Monitor stock and sales.
- View reports and system statistics.
- Manage system settings.

### STAFF
- Manage assigned inventory operations.
- Receive stock.
- Process sales.
- View relevant reports.

### USER
- Has access according to assigned system permissions.

### Public Registration
- New registrations are automatically assigned the STAFF role.
- New accounts receive ACTIVE status.
- Public registration cannot assign ADMIN privileges.

## Screenshots

### Welcome Page

![Welcome Page](screenshots/welcome-page.png)

### Login Page

![Login Page](screenshots/login-page.png)

### Dashboard

![Dashboard](screenshots/dashboard.png)

### Product Management

![Product Management](screenshots/product-management.png)

## Database Configuration
Configure the database in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/glocery_inventory_db
spring.datasource.username=root
spring.datasource.password=
server.port=8081
```

Create the database before running the app:

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS glocery_inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

## Installation and Setup
### Prerequisites
- JDK 21 or newer (`java -version`).
- MySQL 8.x or MariaDB 10.4+ running on `localhost:3306`.
- Network access for the Chart.js CDN (charts are hidden/disabled when offline; the rest of the app still works).

### Setup Steps
1. Clone/download the project and open the project folder.
2. Create the MySQL database (see **Database Configuration**).
3. Update `src/main/resources/application.properties` with your local database credentials if needed.
4. Ensure MySQL/MariaDB is running.

## How to Run the System
1. Run the application (Windows PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

2. Open [http://localhost:8081](http://localhost:8081) and log in.
3. A default administrator account is created during initial setup. Follow the installation instructions to configure your administrator credentials.
4. Change the password immediately after the first login (`My Profile` -> change password).

## Security Features
- BCrypt password hashing.
- CSRF protection for forms.
- Session fixation protection and single-session enforcement.
- Role-based access control (server-side enforcement).
- Public registration cannot assign ADMIN privileges.
- Login/session protection with secure cookie settings (configure `server.servlet.session.cookie.secure=true` over HTTPS in production).
- Recommendation: use a dedicated DB user/password (not root/empty) for shared or production deployment.
- Recommendation: disable SQL logging (`spring.jpa.show-sql=false`) and set `spring.jpa.hibernate.ddl-auto=validate` when schema is stable.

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
│   ├── static/          CSS/JS assets
│   └── templates/       Thymeleaf pages
├── database/            health-check.sql, indexes.sql
├── scripts/             backup.ps1, restore.ps1, e2e-test.ps1
├── docs/                installation, documentation, database review, testing, demo
├── screenshots/         README screenshots
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md
```

## Future Improvements
- Password reset/forgot-password flow.
- Email/SMS alerts for low stock and expiring products.
- Barcode scanning for faster product and sales operations.
- Export reports to PDF/Excel.
- Multi-branch/multi-store support.
- Audit logs for critical user actions.

## Documentation
- [Installation guide](docs/INSTALLATION.md)
- [System documentation](docs/DOCUMENTATION.md)
- [Database review](docs/DATABASE_REVIEW.md)
- [Test report](docs/TEST_REPORT.md)
- [Demo guide](docs/DEMO.md)
