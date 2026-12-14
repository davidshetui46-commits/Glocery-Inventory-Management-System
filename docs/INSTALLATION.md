# Installation Guide

## 1. Requirements

| Component | Minimum | Notes |
| --- | --- | --- |
| JDK | 21 | `java -version` must report 21 or newer |
| Database | MySQL 8.0+ or MariaDB 10.4+ | Must be reachable on `localhost:3306` |
| Maven | Not required separately | Use the included Maven Wrapper |
| OS | Windows, Linux or macOS | Commands below show both variants |
| Browser | Modern browser | Chrome, Edge, Firefox, Safari |

The project was verified with MariaDB 10.4.32 and the MySQL Connector/J driver.

## 2. Create the Database

The application creates tables automatically on first start (`spring.jpa.hibernate.ddl-auto=update`), but the database itself must exist.

Windows (MySQL/MariaDB command line):

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS glocery_inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

Linux/macOS:

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS glocery_inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

If the MySQL client is not on `PATH`, use the full path, for example:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "CREATE DATABASE IF NOT EXISTS glocery_inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

### Optional: dedicated database user

For shared environments, do not use `root`:

```sql
CREATE USER 'glocery_app'@'localhost' IDENTIFIED BY 'change-this-password';
GRANT ALL PRIVILEGES ON glocery_inventory_db.* TO 'glocery_app'@'localhost';
FLUSH PRIVILEGES;
```

## 3. Configure the Application

Edit `src/main/resources/application.properties`:

```properties
server.port=8081
spring.datasource.url=jdbc:mysql://localhost:3306/glocery_inventory_db
spring.datasource.username=root
spring.datasource.password=
```

Spring Boot also accepts overrides without editing the file, for example:

```powershell
$env:SPRING_DATASOURCE_USERNAME = "glocery_app"
$env:SPRING_DATASOURCE_PASSWORD = "change-this-password"
.\mvnw.cmd spring-boot:run
```

or command-line arguments:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.datasource.password=change-this-password"
```

## 4. Run the Application

Development mode (auto-restart via devtools):

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

Open <http://localhost:8081>.

### Build a standalone JAR

```powershell
.\mvnw.cmd clean package
java -jar target\glocery-inventory-0.0.1-SNAPSHOT.jar
```

The packaged JAR does not include devtools restart behavior, which is suitable for demonstrations and production-style runs.

## 5. First Login

When the database has no `ADMIN` user, `DataInitializer` creates:

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | ADMIN |

Steps after the first login:

1. Open **My Profile** and change the admin password.
2. Open **Settings** and set the business name, contacts, currency, low-stock threshold and expiry warning window.
3. Create categories, suppliers and products.
4. Receive stock in batches and record sales.

Public registration creates `STAFF` users. An administrator can change roles or disable accounts under **Users**.

## 6. Optional Database Setup

Run these once from the project root (adjust the client path as needed):

```powershell
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
& $mysql -u root -p glocery_inventory_db < database/indexes.sql
& $mysql -u root -p glocery_inventory_db < database/health-check.sql
```

- `database/indexes.sql`: idempotent performance indexes for reporting and expiry queries.
- `database/health-check.sql`: read-only row counts, referential-integrity checks, stock consistency and settings checks.

## 7. Backup and Restore

Backup:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1
```

Options:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1 `
  -Database glocery_inventory_db -DbUser root -DbPassword "" `
  -MysqlBinDir "C:\Program Files\MySQL\MySQL Server 8.0\bin" `
  -OutputDir "D:\backups"
```

Restore the latest backup:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1
```

Restore a specific file without a prompt:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1 `
  -BackupFile backups\glocery_inventory_db_20261212_181415.sql -Force
```

Restore creates the target database if it does not exist and replaces tables contained in the dump. Test restores against a scratch database (for example `-Database glocery_restore_test`) before restoring production data.

## 8. Verification

With the application running and a clean demo database:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-test.ps1
```

Expected summary: `TOTAL=63 PASSED=63 FAILED=0`.

## 9. Production Checklist

- [ ] Replace `root` with a dedicated database user and a strong password.
- [ ] Serve the application over HTTPS and set `server.servlet.session.cookie.secure=true`.
- [ ] Change the default admin password and remove unused test accounts.
- [ ] Set `spring.jpa.show-sql=false`.
- [ ] After the schema is stable, switch `spring.jpa.hibernate.ddl-auto` from `update` to `validate`.
- [ ] Schedule regular backups using `scripts/backup.ps1` and verify restores.
- [ ] Run `database/health-check.sql` after maintenance.
- [ ] Restrict network access to the database port.
- [ ] Review user roles and disable inactive accounts (`status=INACTIVE` blocks login).

## 10. Troubleshooting

| Symptom | Cause / Fix |
| --- | --- |
| `Port 8081 was already in use` | Another instance is running. Stop it or change `server.port`. |
| `Communications link failure` | Database is not running or the URL/port is wrong. |
| `Access denied for user` | Incorrect username/password in `application.properties` or environment variables. |
| `Unknown database 'glocery_inventory_db'` | Create the database (section 2). |
| Charts do not render | Chart.js CDN is unreachable; application functions remain available. |
| Devtools restart shows a transient bean error | Compilation was read while incomplete. Wait and retry; restart the app if it persists. |
| Login says invalid credentials after importing data | Verify the imported users and password hashes; the seeded admin is only created when no ADMIN exists. |
| `mysqldump`/`mysql` not found | Pass `-MysqlBinDir` to the script or add the MySQL `bin` folder to `PATH`. |
