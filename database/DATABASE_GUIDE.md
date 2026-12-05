# BookNest database: create it yourselves in MySQL

The database language is **SQL** (DDL to create tables, DML for the data, DCL for the user grant).
The product is **MySQL 8.0.16 or newer** (CHECK constraints need 8.0.16). Both of you should build
the same database from the same scripts so the demo works on either laptop.

| Script | What it does | SQL kind |
|---|---|---|
| `01_create_tables.sql` | `CREATE DATABASE booknest`, then the 18 tables with PK / FK / CHECK / UNIQUE / NOT NULL | DDL |
| `02_seed_data.sql` | Sample data for every use case and extension (dates relative to today) | DML |
| `03_drop_tables.sql` | Drops all 18 tables, children first (reset) | DDL |
| `04_test_queries.sql` | SELECTs to show rows before / after each use case in the demo | DML |

## 0. Two ways to have the database

**A. Private server that the app starts by itself (already set up on this laptop in `C:\Users\ASUS\BookNestDB`).**
A copy of MySQL 8.4 lives in that folder - nothing is installed in Windows and no admin rights are needed.
`db.properties` names it:

```
db.server.home=C:/Users/ASUS/BookNestDB/server
db.server.config=C:/Users/ASUS/BookNestDB/my.ini
```

When you log in and nothing answers on port 3306, `DBConnection` starts this server first (class
`booknest.db.LocalDatabaseServer`) and then connects - the first login after a reboot takes a few seconds.
The server keeps running after the app closes, so MySQL Workbench can connect to it too.
Helper scripts in that folder (double-click):

| Script | What it does |
|---|---|
| `start-database.cmd` | starts the server in the background (if it is not running yet) |
| `stop-database.cmd` | stops it cleanly |
| `reset-database.cmd` | puts the demo data back (runs 03, 01 and 02 from `BookNest\database`) - use it before the demo |

Logins on that server: `booknest` / `booknest123` (the app) and `root` / `root123` (admin, this computer only).
MySQL Workbench: new connection, hostname `127.0.0.1`, port `3306`, user `booknest`.

**B. Install MySQL normally (the other laptop, or if you prefer a Windows service).** Follow steps 1 to 6 below.
Then remove the two `db.server.*` lines from `db.properties` (on a computer without that folder they are
ignored anyway, so leaving them does no harm).

## 1. Install MySQL (once)

1. Download **MySQL Installer for Windows** from <https://dev.mysql.com/downloads/installer/>.
2. Choose **Custom** and add **MySQL Server 8.x** and **MySQL Workbench 8.x**.
3. Keep the defaults (port **3306**, "Development Computer"). Set a **root password** and write it down.
4. Finish. MySQL now runs as a Windows service (`MySQL80`) every time the laptop starts.

## 2. Create the database and the user (DCL, once)

1. Open **MySQL Workbench** and click the **Local instance MySQL80** tile. Log in as `root`.
2. Open a new query tab (File > New Query Tab) and paste:

   ```sql
   CREATE DATABASE IF NOT EXISTS booknest;
   CREATE USER IF NOT EXISTS 'booknest'@'localhost' IDENTIFIED BY 'booknest123';
   GRANT ALL PRIVILEGES ON booknest.* TO 'booknest'@'localhost';   -- DCL
   FLUSH PRIVILEGES;
   ```

3. Press the lightning bolt **Execute** button (or Ctrl+Shift+Enter). Every line should show a green tick.

## 3. Create the tables and load the data

1. **File > Open SQL Script...** and choose `database\01_create_tables.sql`. Press **Execute**.
2. **File > Open SQL Script...** and choose `database\02_seed_data.sql`. Press **Execute**.
   The last result says `Seed data loaded`.

## 4. Check it worked

Run in a query tab:

```sql
USE booknest;
SHOW TABLES;                      -- 18 tables
SELECT COUNT(*) FROM book_copy;   -- 560 (60 course books + 500 in the reading collection)
SELECT COUNT(*) FROM member;      -- 20
SELECT * FROM app_setting;        -- FINE_STRATEGY = PER_DAY, DAILY_FINE = 20, FINE_LIMIT = 500 ...
```

(On Windows MySQL stores table names in lower case, so `book_copy` and `BOOK_COPY` both work.)

## 5. Point the Java program at it

The file `BookNest\db.properties` is read by `DBConnection` when the program starts:

```
db.url=jdbc:mysql://localhost:3306/booknest
db.user=booknest
db.password=booknest123
```

If you used a different user, password or port, change it here (a template is in `db.properties.example`).

## 6. Reset any time

Run `03_drop_tables.sql`, then `01_create_tables.sql` and `02_seed_data.sql` again.
Do this before a demo so every number matches the demo data exactly.

## 7. The 18 tables

| Table | Domain class(es) | Notes |
|---|---|---|
| MEMBERSHIP_CATEGORY | MembershipCategory | limits > 0, deposit >= 0, name UNIQUE |
| STAFF | Staff, Librarian, LibraryAdministrator | one table for the hierarchy, `role` decides the subclass |
| MEMBER | Member | status CHECK, institutional_id UNIQUE |
| TITLE | Title | isbn UNIQUE, replacement_cost >= 0 |
| BOOK_COPY | BookCopy | status CHECK |
| LOAN | Loan | due_date >= issued_on, `returned_on IS NULL` = still out |
| RESERVATION | Reservation | status CHECK, queue_position > 0 |
| PAYMENT | Payment | method / status CHECK, amount > 0 |
| CHARGE | Charge, OverdueFine, ReplacementCharge | one table for the hierarchy, `charge_type` decides the subclass |
| LOSS_DAMAGE_REPORT | LossDamageReport | kind CHECK |
| BOOK_SUPPLIER | BookSupplier | name UNIQUE |
| ACQUISITION_ORDER | AcquisitionOrder | status CHECK |
| ORDER_LINE | OrderLine | composite PK, ON DELETE CASCADE (composition), received <= ordered |
| SEARCH_RECORD | SearchRecord | the demand log |
| LIBRARY_REPORT | LibraryReport | period_to >= period_from |
| AUDIT_ENTRY | AuditTrail.Entry | who / what / when |
| NOTIFICATION | Notification | simulated email / SMS / app messages |
| APP_SETTING | (settings) | fine strategy, daily fine, fine limit, processing fee, channel, budget |

## Backup option: Oracle XE

The business layer only talks to DAO interfaces created by `DAOFactory.getDAOFactory(DBType)`,
so another vendor can be added without touching `bl` or `ui`: write `OracleDAOFactory` + Oracle DAO
classes, add them in `DAOFactory`, and set `db.url=jdbc:oracle:thin:@localhost:1521/XEPDB1`.
The SQL scripts would need Oracle syntax (sequences / IDENTITY instead of AUTO_INCREMENT, NUMBER(1) for BOOLEAN).

## Troubleshooting

| Symptom | Fix |
|---|---|
| App says **Cannot connect to database** | Way A: check `db.server.home` / `db.server.config` in `db.properties` and look at `C:\Users\ASUS\BookNestDB\logs\mysql-error.log`. Way B: the `MySQL80` service is stopped (start it from Windows Services or Workbench), or `db.properties` has the wrong port. |
| App says **refused the login of user** | MySQL is running but `db.user` / `db.password` in `db.properties` do not match. |
| App says **the database in db.url does not exist** | Run `01_create_tables.sql` and `02_seed_data.sql` (or `reset-database.cmd`). |
| `Access denied for user 'booknest'@'localhost'` | Run step 2 again as root. |
| `Table 'booknest.member' doesn't exist` | Run `01_create_tables.sql`. |
| `Check constraint ... is violated` while running 02 | You are on MySQL older than 8.0.16 - upgrade. |
| Error 1451 / 1452 while running 01 | Tables already exist - run `03_drop_tables.sql` first. |
