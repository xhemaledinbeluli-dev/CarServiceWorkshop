# GarageFlow · Car Service Workshop

This is a school project for the **Software Engineering** subject at Cacttus Education, 2026–2027.

**Student:** Xhemaledin Beluli

GarageFlow is a desktop application for a small car service workshop. It keeps customers, vehicles, service orders, parts and payments in one place, instead of on paper job cards and in Excel.

**Built with:** Java 25, JavaFX, Maven, HikariCP and SQL Server (T-SQL)

## Progress

The project has two phases:

- **Phase 1 (done):** the requirements document and the SQL Server database
- **Phase 2 (in progress):** the JavaFX application, built step by step

| Part of the application | Status |
|---|---|
| Main window and database connection | Done |
| Customers: search, add, edit, delete | Done |
| Vehicles: search, register, edit, delete | Done |
| Service orders: list of active orders, open a new order | Done |
| Order details: add work and parts, complete the order | Done |
| Payments: full or partial, close a paid order | Done |
| Login and roles: Advisor, Mechanic, Manager | Done |
| Late cars and vehicle history | Done |
| Manager screens: stock, catalogue, employees | Done |
| Reports: work per mechanic, revenue per part | Done |
| Statistics: key numbers and charts | Done |
| Automatic tests (JUnit) | Planned |

All the steps are in [PLAN.md](PLAN.md).

## Project structure

| Folder or file | What is in it |
|---|---|
| `docs/` | The Phase 1 requirements document |
| `db/` | The SQL scripts: tables, sample data, views and stored procedures |
| `CarServiceWorkshop/` | The Java application |
| `PLAN.md` | The build plan for Phase 2 |

The Java code is split into layers: `ui` (screens) → `service` (input checks) → `repository` (database access).

## How to run it

You need SQL Server 2016 or newer and JDK 25.

### 1. Create the database

**Option 1 – SSMS:** open the files in `db/` and run them in this order:

1. `01_schema.sql` – creates the database `CarServiceDB` with its tables and constraints
2. `02_seed.sql` – adds the sample data
3. `03_logic.sql` – adds the views, stored procedures and reports

**Option 2 – Command line:**

```
sqlcmd -S localhost -E -C -f 65001 -i db/01_schema.sql
sqlcmd -S localhost -E -C -f 65001 -i db/02_seed.sql
sqlcmd -S localhost -E -C -f 65001 -i db/03_logic.sql
```

**Warning:** `01_schema.sql` deletes `CarServiceDB` and creates it again, so running it a second time removes all the data you added.

**Note:** the last call in `03_logic.sql` is meant to fail with
`Not enough stock for "Clutch kit": only 0 left.` It shows that nothing is saved when there is not enough stock.

### 2. Add the connection settings

The application connects over TCP/IP on port 1433. If TCP/IP is off, turn it on in SQL Server Configuration Manager and restart SQL Server.

Create the file `CarServiceWorkshop/src/main/resources/db.properties` with your own user and password:

```properties
db.url=jdbc:sqlserver://localhost:1433;databaseName=CarServiceDB;encrypt=true;trustServerCertificate=true;loginTimeout=5
db.user=YOUR_USER
db.password=YOUR_PASSWORD
```

This file is in `.gitignore`, so the password is never uploaded.

### 3. Set the passwords

The sample employees have no passwords yet, so nobody can log in. Run `SetPassword.java` in IntelliJ IDEA and enter an email and a new password (at least 8 characters) for each employee you want to use, for example:

| Email | Role |
|---|---|
| `agron.lleshi@example.com` | Manager |
| `blerta.hasani@example.com` | Advisor |
| `valon.rama@example.com` | Mechanic |

Only a hash of the password is saved. If you run `02_seed.sql` again, set the passwords again.

### 4. Start the application

**IntelliJ IDEA:** open the `CarServiceWorkshop` folder and run `Main.java`.

**Maven:**

```
cd CarServiceWorkshop
mvn compile javafx:run
```
