# GarageFlow: build plan (Phase 2, JavaFX)

Build one step at a time. Each step ends with an app that runs, a check you can do by hand, and a commit. Do not start a step before the previous check passes.

| Step | What you build | Requirements | Status |
|---|---|---|---|
| 0 | Database connection settings | NFR-06 | Done |
| 1 | Empty window that connects to the database | – | Done |
| 2 | Customers | FR-01, FR-02 | Done |
| 3 | Vehicles | FR-03 | Done |
| 4 | Active orders, open an order | FR-04, UC-01 | Done |
| 5 | Order details: work and parts | FR-05, FR-06, UC-02 | Done |
| 6 | Payment | FR-07, UC-03 | Done |
| | **MVP finished** | | **Done** |
| 7 | Login and roles | NFR-03 | Done |
| 8 | Late cars and vehicle history | FR-08, FR-09 | Done |
| 9 | Manager screens | FR-10, FR-11 | Done |
| 10 | Reports | FR-12 | Done |
| 11 | JUnit tests | US-01 to US-03 | Another day |
| 12 | Final check and defense | all | Another day |

**Left for another day:** step 11 (JUnit is not covered in class yet), step 12, and cancelling an order (see "Not in the plan"). The app works without them.

## How the code is organised

Everything goes under `CarServiceWorkshop/src/main/java/com/xhemaledinbeluli/`. Each layer only talks to the one below it.

| Package | Job | Must not contain |
|---|---|---|
| `ui` | Screens, buttons, message windows | SQL |
| `service` | Checks the input, then calls the repository | SQL, JavaFX |
| `repository` | Calls procedures and runs queries, returns objects | Input checks, JavaFX |
| `model` | Plain classes, one per table or view | Logic |
| `config` | Opens the database connection | Anything else |

Rules for every step:

- **The database already protects the business rules.** If a stored procedure exists, call it. Do not write the same rule again as SQL in Java.
- Open connections, statements and results in `try-with-resources`, so they always close.
- Always pass values with `?`. Never join user text into SQL.
- Use `BigDecimal` for money and `LocalDate` / `LocalDateTime` for dates.
- **Errors:** procedures throw numbers from 50000 up, with messages written for the user. Show those as they are. Any other database error gets a general message.

---

## Step 0. Prepare the database

`db.properties` uses port 1434. On this computer that is SQL Server's **admin connection**, which allows only one connection at a time. Normal TCP/IP is turned off. The app would seem to work, then fail as soon as a second connection opens.

1. Open **SQL Server Configuration Manager** → SQL Server Network Configuration → Protocols for MSSQLSERVER → enable **TCP/IP**.
2. Restart the **SQL Server (MSSQLSERVER)** service.
3. In `src/main/resources/db.properties`, change the port in `db.url` from `1434` to `1433`.
4. Run `01_schema.sql`, `02_seed.sql` and `03_logic.sql` again, in that order. This deletes your test data and gives you the numbers used in the checks below.

**Check:** `sqlcmd -S tcp:localhost,1433 -E -C -Q "SELECT DB_NAME()"` answers without an error.

**Commit:** `.gitignore` and `pom.xml`: "Add JavaFX and SQL Server driver". First run `git status` and make sure `db.properties` is **not** listed, because it holds your password.

## Step 1. Window and connection

**Create**
- `config/DbConnection`: reads `db.properties` and returns a connection. Since step 8 it comes from a connection pool (HikariCP), because opening a new one takes about half a second
- `ui/Dialogs`: one method for information, one for errors
- `ui/GarageFlowApp`: extends `Application`, tests the connection, shows an empty window (step 2 adds the menu)
- `Main`: only launches `GarageFlowApp`. It must **not** extend `Application`, or IntelliJ's Run button fails with "JavaFX runtime components are missing"

**Check:** the window opens. Then stop SQL Server and start the app again: you get a clear message, not a crash.

**Commit:** "Add main window and database connection"

## Step 2. Customers (FR-01, FR-02)

This step goes through all the layers once. Every later step copies its shape.

**Create, in this order**
1. `model/Customer`
2. `repository/CustomerRepository`: `usp_Customer_Create`, `_Search`, `_GetById`, `_Update`, `_Delete`
3. `service/Validation`: required and optional text
4. `service/CustomerService`: required fields, phone and email format
5. `resources/style.css`: all the colours and sizes, used by every screen
6. `ui/MainView`: the menu on the left. Each later step adds its screen with one `addScreen(...)` line in `GarageFlowApp`
7. `ui/Tables`: small helper for table columns
8. `ui/CustomerForm`: the panel for new and edit
9. `ui/CustomerView`: search box, table and status labels

**Watch out**
- `usp_Customer_Search` does not return the address. Load the customer with `_GetById` before editing, or saving will erase the address.
- `usp_Customer_Delete` only deactivates a customer who has vehicles. Tell the user which of the two happened.

**Check**
- The list shows 9 active customers.
- Register one with phone `+383 44 123 401` → "A customer with this phone number already exists."

**Commit:** "Add customer registration and search"

## Step 3. Vehicles (FR-03)

**Create:** `model/Vehicle`, `Make`, `VehicleModel` · `repository/VehicleRepository`, `MakeRepository` · `service/VehicleService` · `ui/VehicleForm`, `VehicleView`, `Notice` (the green message, now shared by both screens)

**Details**
- There is no procedure for vehicles, so use a normal `INSERT` with `?`.
- Choose the make first; the model list then shows only that make's models.
- Save the plate and VIN in capital letters. A VIN has 17 characters and never I, O or Q.
- Fuel is a fixed list: Petrol, Diesel, Hybrid, Electric, LPG.
- Plate and VIN are unique. Check both first and show a friendly message.
- The mileage can be typed only for a new vehicle. After that only opening a service order changes it (step 4).
- A vehicle with service orders is never deleted, because its history must be kept.

**Check:** add a car to Genta Sadiku, who has none. Adding the same plate again is refused.

**Commit:** "Add vehicle registration"

## Step 4. Active orders and opening an order (UC-01)

**Create:** `model/ServiceOrderTotal` · `repository/ServiceOrderRepository` · `service/ServiceOrderService`, `CurrentUser` · `ui/ServiceOrderView`, `OpenOrderForm`, and the shared helpers `Forms`, `Formats`, `StatusCell`

**Details**
- The list reads `vw_ServiceOrderTotals` where the status is Open, InProgress or Completed.
- It is the first screen, with the earliest promised date on top.
- The form follows UC-01: enter plate → show car, owner and last mileage → enter mileage, complaint and promised date → `usp_ServiceOrder_Open` → show the order number.
- Java only checks missing input. The procedure checks the rules, and its message is shown as it is.
- There is no login yet, so `CurrentUser` always returns employee 2 (Blerta, Advisor). Step 7 replaces only this class.

**Check**
- The list shows 4 orders: 9, 10, 11 and 12.
- Open an order for `04-321-LM` with 103400 km → a new order appears as Open. **Keep it for steps 5 and 6.**
- Try `03-412-GH` → "This vehicle already has an active service order (#9)."

**Commit:** "Add active orders list and open order"

## Step 5. Order details: work and parts (UC-02)

**Create:** `model/OrderServiceLine`, `OrderPartLine`, `Part`, `ServiceType`, `Employee` · `repository/PartRepository`, `ServiceTypeRepository`, `EmployeeRepository` · `ui/OrderDetailsView`, `AddWorkForm`, `AddPartForm`, `StatusLabel`

**Details**
- Click an order (or press Enter on it) to see its work, its parts and its totals.
- **Add work:** choose service, mechanic and hours → `usp_ServiceOrder_AddService`. An empty price means the catalogue price.
- **Add part:** enter part number → show name, price and stock → enter quantity → `usp_ServiceOrder_AddPart`.
- The forms stay open after adding, so several services or parts can be added one after another.
- **Complete:** `usp_ServiceOrder_Complete`. An order with a total of 0 € is closed at once, because there is nothing to pay. After that the buttons for adding are hidden.
- Refresh the screen from the database after every action. Do not calculate totals or stock in Java.

**Check**, on the order from step 4
- Add "Oil and filter change", 1 × `OF-1001` and 5 × `EO-5W30-1L` → total **98.50 €**, and the oil filter stock goes from 23 to 22.
- Add `CL-5001` → `Not enough stock for "Clutch kit": only 0 left.`
- Complete the order → its status is Completed.

**Commit:** one for work, one for parts: "Add work to an order", "Add parts and lower the stock"

## Step 6. Payment (UC-03)

**Create:** `model/PaymentMethod` · `repository/PaymentRepository` · `service/PaymentService` · `ui/PaymentForm`, opened with **Take payment** on a completed order

**Details:** show labour, parts, total, paid and balance. Enter the amount and the method → `usp_Payment_Record`. If the balance becomes 0, show "Paid in full".

**Check**
- Pay 98.50 € on the order from step 5 → it becomes Closed and leaves the list.
- Order 9 has 28.00 € open. Pay 100 → "The amount is higher than the open balance (28.00 €)."
- Pay 28 → order 9 is Closed. Now open an order for `03-412-GH` with 60000 km → "Mileage cannot be lower than the last recorded mileage (64200 km)." This only works **after** order 9 is closed, because the active-order check comes first.

**Commit:** "Add payments and close paid orders"

**The MVP is finished here.** If time is short, do step 7, then 11 and 12.

## Step 7. Login and roles (NFR-03)

The hashes in `02_seed.sql` are random, so nobody can log in yet.

**Create**
- `service/PasswordHasher`: PBKDF2 with a random salt. It is part of Java, so no library is needed. Save iterations, salt and hash together in `PasswordHash`
- `SetPassword`: a small class with its own `main` that asks for an email and a password and saves the hash
- `service/LoginService`, `model/Role` and `model/LoginAccount`
- `ui/LoginView`, and `CurrentUser` now holds the employee who logged in
- The menu shows the name and the role, with **Log out**

**Who sees what**

| | Advisor | Mechanic | Manager |
|---|---|---|---|
| Customers, vehicles, open and complete an order, payment | yes | no | yes |
| Active orders | yes | yes | yes |
| Add work and parts | no | yes | yes |
| Stock, catalogue, employees, reports | no | no | yes |

**Watch out**
- Hiding a button is not enough: the services check the role too.
- Use the same message for a wrong email and a wrong password.
- Inactive employees cannot log in.
- Running `02_seed.sql` again removes the passwords, so run `SetPassword` again after it.

**Check:** log in once with each role. Shpend (inactive) is refused. In the database, `PasswordHash` never shows the password.

**Commit:** "Add login and roles"

## Step 8. Late cars and vehicle history (FR-08, FR-09)

**Create:** `model/Visit` · `ui/VehicleHistoryView`. The late filter is in `ui/ServiceOrderView`.

- **Late cars:** a "Late only" filter on the order list, with the phone and the days late. Copy query **R5** from `03_logic.sql`.
- **History:** enter a plate → every order of that car, with its work and parts. Advisor and Manager only.
- Load the whole history over one connection: opening a connection takes about half a second, a query only a few milliseconds.

**Check** (with fresh sample data)**:** order 10 is late. `02-118-CD` shows orders 2 and 12.

**Commit:** "Add late cars and vehicle history"

## Step 9. Manager screens (FR-10, FR-11)

**Create:** `ui/ManagerView` and `ui/ManagerForm` (shared by the three screens) · `PartForm`, `ServiceTypeForm`, `EmployeeForm` · `service/PartService`, `ServiceTypeService`, `EmployeeService` · `model/StaffMember`

- **Low stock:** a "Low stock only" filter on the parts, with the quantity to order from `vw_LowStockParts`.
- **Parts, services, employees:** list, add and edit. Use normal SQL with `?`.

**Watch out**
- To receive parts, **add** the quantity in SQL (`StockQuantity = StockQuantity + ?`). Saving a number read earlier could overwrite a part used in the meantime.
- Services and employees are never deleted, only deactivated, because old orders point to them. Parts have no `IsActive` column, so do not offer a delete button.
- The manager cannot change their own role or make themselves inactive, so there is always a manager who can log in.

**Check:** low stock shows 3 parts: clutch kit, water pump and front brake disc. Change a price → old orders keep the old price.

**Commit:** "Add manager screens for parts, services and employees"

## Step 10. Reports (FR-12)

**Create:** `ui/ReportView` · `service/ReportService` · `repository/ReportRepository` · `model/MechanicReportRow`, `PartReportRow`

- Hours and labour per mechanic: query **R2**, without the `HAVING` line, so every mechanic with work is listed.
- Revenue per part: query **R4**.

**Extra (not in the requirements): Statistics.** `ui/StatisticsView` · `service/StatisticsService` · `repository/StatisticsRepository`: received this month, still to pay, average finished order, cars in the workshop, money per month and the most requested services.

**Check:** the numbers match the same queries in SSMS.

**Commit:** "Add reports and statistics"

## Step 11. JUnit tests (another day)

**Waits until** JUnit is covered in class.

Add JUnit 5 and the Surefire plugin to `pom.xml`. Put the tests in `src/test/java`.

1. Tests without a database: `Validation`, phone, email, VIN, `PasswordHasher`.
2. One test for each acceptance criterion in section A4 of the Word document (7 in total). These use the database, so run `01 → 03` before them.

**Check:** all tests are green twice, with the database rebuilt in between.

**Commit:** "Add tests for the user stories"

## Step 12. Final check and defense (another day)

- [ ] Rebuild the database and go through UC-01, UC-02 and UC-03 in the app
- [ ] Type wrong values in every form: you always get a message, never a crash
- [ ] Add to `README.md` how to create `db.properties` and how to start the app
- [ ] `git log --all -- "*db.properties"` shows nothing
- [ ] You can explain each layer, and why the rules are in the database

## Not in the plan

**Cancelling an order (another day).** The status `Cancelled` exists, but no requirement asks for it and there is no procedure. If you want it, write a procedure that also puts the used parts back in stock.
