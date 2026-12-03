# GarageFlow · Car Service Workshop

**Student:** Xhemaledin Beluli · Software Engineering · Cacttus Education 2026–2027

GarageFlow is a system for a small car service workshop. It manages customers, vehicles, service orders, parts and payments.

- **Phase 1:** requirements and the SQL Server database (`docs/` and `db/`)
- **Phase 2:** a Java desktop application (JavaFX) that uses this database

## How to create the database

You need SQL Server 2016 or newer.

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

`01_schema.sql` can be run again at any time: it deletes and re-creates the database.

**Note:** the last call in `03_logic.sql` is meant to fail with
`Not enough stock for "Clutch kit": only 0 left.` It shows that nothing is saved when there is not enough stock.
