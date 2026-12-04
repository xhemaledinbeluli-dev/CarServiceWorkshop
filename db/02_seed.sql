/* =====================================================================
   GarageFlow · Car Service Workshop
   02_seed.sql  -  invented but realistic sample data
   Run after 01_schema.sql (on a freshly created database, so the
   IDENTITY values start at 1 and the IDs below are predictable).

   All people, phone numbers, plates and VINs are invented.
   Emails use the reserved domain example.com.

   Edge cases included on purpose:
     - Customer 9 (Ilir Kastrati) is inactive.
     - Customer 10 (Genta Sadiku) has no vehicle yet.
     - Customer 3 (Driton Hoxha) has no email.
     - Employee 8 (Shpend Ahmeti) is an inactive mechanic.
     - Order 3 was paid in two payments.
     - Order 8 was cancelled.
     - Order 9 is completed but not paid (open balance).
     - Order 10 is overdue: the promised date has passed and the car is not ready.
     - Part 9 (clutch kit) is out of stock; parts 5 and 7 are below the reorder level.
   ===================================================================== */

USE CarServiceDB;
GO

-- Filtered indexes need these settings (SSMS has them ON, sqlcmd does not)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

SET NOCOUNT ON;

/* ---------- Makes (lookup) ---------- */
INSERT INTO dbo.Makes (Name) VALUES
 (N'Volkswagen'),      -- 1
 (N'Audi'),            -- 2
 (N'BMW'),             -- 3
 (N'Mercedes-Benz'),   -- 4
 (N'Toyota'),          -- 5
 (N'Renault'),         -- 6
 (N'Škoda');           -- 7

/* ---------- Models ---------- */
INSERT INTO dbo.Models (MakeId, Name) VALUES
 (1, N'Golf'),         -- 1
 (1, N'Passat'),       -- 2
 (1, N'Tiguan'),       -- 3
 (2, N'A4'),           -- 4
 (2, N'A6'),           -- 5
 (3, N'3 Series'),     -- 6
 (3, N'X5'),           -- 7
 (4, N'C-Class'),      -- 8
 (4, N'E-Class'),      -- 9
 (5, N'Corolla'),      -- 10
 (5, N'RAV4'),         -- 11
 (6, N'Clio'),         -- 12
 (7, N'Octavia');      -- 13

/* ---------- Customers ---------- */
INSERT INTO dbo.Customers (FirstName, LastName, Phone, Email, Address, IsActive) VALUES
 (N'Arben',    N'Gashi',    N'+383 44 123 401', N'arben.gashi@example.com',    N'Rr. Agim Ramadani 12, Prishtinë', 1),  -- 1
 (N'Vlora',    N'Berisha',  N'+383 45 223 402', N'vlora.berisha@example.com',  N'Rr. UÇK 45, Prishtinë',            1),  -- 2
 (N'Driton',   N'Hoxha',    N'+383 49 323 403', NULL,                          N'Fushë Kosovë',                     1),  -- 3 (no email)
 (N'Teuta',    N'Morina',   N'+383 44 423 404', N'teuta.morina@example.com',   N'Rr. Fehmi Agani 8, Prishtinë',     1),  -- 4
 (N'Besnik',   N'Krasniqi', N'+383 44 523 405', N'besnik.krasniqi@example.com',N'Lagjja Dardania, Prishtinë',       1),  -- 5
 (N'Liridona', N'Shala',    N'+383 45 623 406', N'liridona.shala@example.com', N'Obiliq',                           1),  -- 6
 (N'Faton',    N'Bytyqi',   N'+383 49 723 407', N'faton.bytyqi@example.com',   N'Rr. Garibaldi 3, Prishtinë',       1),  -- 7
 (N'Mimoza',   N'Rexhepi',  N'+383 44 823 408', N'mimoza.rexhepi@example.com', N'Lipjan',                           1),  -- 8
 (N'Ilir',     N'Kastrati', N'+383 45 923 409', N'ilir.kastrati@example.com',  N'Podujevë',                         0),  -- 9 (inactive)
 (N'Genta',    N'Sadiku',   N'+383 49 023 410', N'genta.sadiku@example.com',   NULL,                                1);  -- 10 (no vehicle)

/* ---------- Vehicles ----------
   Mileage = MileageIn of the vehicle's latest service order. */
INSERT INTO dbo.Vehicles (CustomerId, ModelId, PlateNumber, VIN, [Year], FuelType, Mileage) VALUES
 (1,  1, N'01-234-AB', 'WVWZZZ1KZBW100001', 2011, N'Diesel', 238000),  -- 1  Golf
 (1, 10, N'01-555-KL', 'JTDBR32E720100002', 2019, N'Hybrid',  86500),  -- 2  Corolla
 (2,  4, N'02-118-CD', 'WAUZZZ8K9DA100003', 2013, N'Diesel', 198500),  -- 3  A4
 (3,  6, N'01-777-EF', 'WBA8E11050K100004', 2016, N'Diesel', 170100),  -- 4  3 Series
 (4, 12, N'03-412-GH', 'VF1RJA00X5R100005', 2018, N'Petrol',  64200),  -- 5  Clio
 (5,  8, N'01-905-JK', 'WDD2050041F100006', 2017, N'Diesel', 139500),  -- 6  C-Class
 (6, 13, N'04-321-LM', 'TMBJG7NE5K0100007', 2020, N'Diesel',  95000),  -- 7  Octavia
 (7, 11, N'01-610-NP', 'JTMW43FV40D100008', 2022, N'Hybrid',  41000),  -- 8  RAV4
 (8,  2, N'05-208-RS', 'WVWZZZ3CZEE100009', 2014, N'Diesel', 228000),  -- 9  Passat
 (9,  7, N'01-999-TU', 'WBAKS410000100010', 2015, N'Diesel', 205000),  -- 10 X5 (inactive owner)
 (5,  9, N'01-906-VW', 'WDD2130041A100011', 2021, N'Diesel',  58000);  -- 11 E-Class

/* ---------- Employees ----------
   PasswordHash: random placeholder hashes. No real password is stored in
   the repository; the Java application sets real hashes in Phase 2. */
INSERT INTO dbo.Employees (FirstName, LastName, Email, Phone, PasswordHash, [Role], Specialization, HireDate, IsActive) VALUES
 (N'Agron',    N'Lleshi',  N'agron.lleshi@example.com',    N'+383 44 100 001', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Manager',  NULL,                     '2018-03-01', 1),  -- 1
 (N'Blerta',   N'Hasani',  N'blerta.hasani@example.com',   N'+383 44 100 002', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Advisor',  NULL,                     '2019-06-15', 1),  -- 2
 (N'Kushtrim', N'Avdiu',   N'kushtrim.avdiu@example.com',  N'+383 44 100 003', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Advisor',  NULL,                     '2022-01-10', 1),  -- 3
 (N'Valon',    N'Rama',    N'valon.rama@example.com',      N'+383 44 100 004', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Mechanic', N'Engine and diagnostics', '2018-04-01', 1),  -- 4
 (N'Egzon',    N'Mustafa', N'egzon.mustafa@example.com',   N'+383 44 100 005', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Mechanic', N'Brakes and suspension',  '2020-09-01', 1),  -- 5
 (N'Arlind',   N'Zeqiri',  N'arlind.zeqiri@example.com',   N'+383 44 100 006', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Mechanic', N'Electrical and A/C',     '2021-02-15', 1),  -- 6
 (N'Dardan',   N'Osmani',  N'dardan.osmani@example.com',   N'+383 44 100 007', CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Mechanic', N'Tyres and alignment',    '2023-05-02', 1),  -- 7
 (N'Shpend',   N'Ahmeti',  N'shpend.ahmeti@example.com',   NULL,               CONVERT(NVARCHAR(64), HASHBYTES('SHA2_256', CONVERT(NVARCHAR(36), NEWID())), 2), N'Mechanic', N'Engine',                 '2017-08-01', 0);  -- 8 (inactive)

/* ---------- ServiceTypes (catalogue) ---------- */
INSERT INTO dbo.ServiceTypes (Name, StandardPrice, StandardHours) VALUES
 (N'Oil and filter change',          45.00, 0.5),  -- 1
 (N'Front brake pads replacement',   60.00, 1.0),  -- 2
 (N'Computer diagnostics',           25.00, 0.5),  -- 3
 (N'Timing belt replacement',       220.00, 4.0),  -- 4
 (N'Air conditioning service',       50.00, 1.0),  -- 5
 (N'Wheel alignment',                35.00, 0.5),  -- 6
 (N'Clutch replacement',            280.00, 5.0),  -- 7
 (N'Battery replacement',            15.00, 0.3),  -- 8
 (N'Technical inspection check-up',  30.00, 1.0);  -- 9

/* ---------- Parts (stock after the orders below) ---------- */
INSERT INTO dbo.Parts (PartNumber, Name, UnitPrice, StockQuantity, ReorderLevel) VALUES
 (N'OF-1001',    N'Oil filter',                     8.50, 24, 10),  -- 1
 (N'EO-5W30-1L', N'Engine oil 5W-30 (1 L)',         9.00, 60, 20),  -- 2
 (N'AF-2002',    N'Air filter',                    14.00, 12,  5),  -- 3
 (N'BP-3001',    N'Front brake pads (set)',        42.00,  6,  4),  -- 4
 (N'BD-3002',    N'Front brake disc',              55.00,  2,  4),  -- 5  below reorder level
 (N'TB-4001',    N'Timing belt kit',              165.00,  3,  2),  -- 6
 (N'WP-4002',    N'Water pump',                    78.00,  1,  2),  -- 7  below reorder level
 (N'BAT-70AH',   N'Battery 70 Ah',                 95.00,  5,  3),  -- 8
 (N'CL-5001',    N'Clutch kit',                   240.00,  0,  1),  -- 9  out of stock
 (N'CF-6001',    N'Cabin air filter',              12.00, 15,  5),  -- 10
 (N'SP-7001',    N'Spark plug',                     7.50, 32, 12),  -- 11
 (N'AC-8001',    N'A/C refrigerant R1234yf (100 g)', 6.00, 40, 10), -- 12
 (N'WB-9001',    N'Wiper blade set',               18.00, 10,  4);  -- 13

/* ---------- ServiceOrders ----------
   Orders 1-9 are history with fixed dates.
   Orders 10-12 are "current" and use dates relative to today, so the
   overdue order stays overdue whenever the scripts are run. */
DECLARE @Today DATE = CAST(GETDATE() AS DATE);

INSERT INTO dbo.ServiceOrders (VehicleId, AdvisorId, OpenedAt, PromisedDate, CompletedAt, [Status], MileageIn, Complaint) VALUES
 (1, 2, '2026-09-08 08:30', '2026-09-08', '2026-09-08 11:00', N'Closed',    238000, N'Regular service: oil and filters.'),                 -- 1
 (3, 3, '2026-09-15 09:00', '2026-09-17', '2026-09-17 16:00', N'Closed',    192000, N'Grinding noise when braking.'),                      -- 2
 (4, 2, '2026-09-22 08:00', '2026-09-24', '2026-09-25 15:30', N'Closed',    170100, N'Timing belt is due; small coolant leak.'),           -- 3
 (6, 3, '2026-10-02 10:00', '2026-10-02', '2026-10-02 14:00', N'Closed',    139500, N'Air conditioning does not cool.'),                   -- 4
 (7, 2, '2026-10-09 08:15', '2026-10-09', '2026-10-09 12:00', N'Closed',     95000, N'Oil change; car pulls to the right.'),               -- 5
 (9, 3, '2026-10-14 09:30', '2026-10-16', '2026-10-17 17:00', N'Closed',    228000, N'Clutch slips in third gear.'),                       -- 6
 (10,2, '2026-10-20 08:00', '2026-10-20', '2026-10-20 10:00', N'Closed',    205000, N'Car does not start in the morning.'),                -- 7
 (2, 3, '2026-11-03 08:30', '2026-11-03', NULL,               N'Cancelled',  86500, N'Inspection; customer cancelled before work began.'), -- 8
 (5, 2, '2026-11-10 09:00', '2026-11-10', '2026-11-10 13:00', N'Completed',  64200, N'Check-up before the yearly registration.'),         -- 9  not paid yet
 (8, 3, DATEADD(HOUR, 8, CAST(DATEADD(DAY, -6, @Today) AS DATETIME2(0))), DATEADD(DAY, -4, @Today), NULL, N'InProgress', 41000, N'Engine warning light; engine runs rough.'), -- 10 overdue
 (11,2, DATEADD(HOUR, 9, CAST(DATEADD(DAY, -1, @Today) AS DATETIME2(0))), DATEADD(DAY,  2, @Today), NULL, N'InProgress', 58000, N'Front brakes squeal.'),                     -- 11
 (3, 3, DATEADD(HOUR, 8, CAST(@Today AS DATETIME2(0))),                    DATEADD(DAY,  1, @Today), NULL, N'Open',      198500, N'Oil service; noise from the front suspension.'); -- 12

/* ---------- OrderServices (labour lines) ---------- */
INSERT INTO dbo.OrderServices (ServiceOrderId, ServiceTypeId, MechanicId, LaborHours, Price) VALUES
 (1,  1, 4, 0.5,  45.00),
 (2,  2, 5, 1.2,  60.00),
 (3,  4, 4, 4.5, 220.00),
 (3,  3, 6, 0.5,  25.00),
 (4,  5, 6, 1.0,  50.00),
 (5,  1, 4, 0.5,  45.00),
 (5,  6, 7, 0.6,  35.00),
 (6,  7, 5, 5.5, 280.00),
 (7,  8, 6, 0.3,  15.00),
 (7,  3, 6, 0.5,  25.00),
 (9,  9, 7, 1.0,  30.00),
 (10, 3, 4, 0.5,  25.00),
 (11, 2, 5, 1.0,  60.00);

/* ---------- OrderParts (parts used, price at the time of use) ---------- */
INSERT INTO dbo.OrderParts (ServiceOrderId, PartId, Quantity, UnitPrice) VALUES
 (1,  1, 1,   8.50),
 (1,  2, 5,   9.00),
 (1,  3, 1,  14.00),
 (2,  4, 1,  42.00),
 (2,  5, 2,  55.00),
 (3,  6, 1, 165.00),
 (3,  7, 1,  78.00),
 (4, 12, 6,   6.00),
 (5,  1, 1,   8.50),
 (5,  2, 5,   9.00),
 (5, 10, 1,  12.00),
 (6,  9, 1, 240.00),
 (7,  8, 1,  95.00),
 (9, 13, 1,  18.00),
 (9, 11, 4,   7.50),
 (10,11, 4,   7.50),
 (11, 4, 1,  42.00);

/* ---------- Payments ----------
   Order totals: 1 = 112.50 · 2 = 212.00 · 3 = 488.00 (two payments)
                 4 = 86.00 · 5 = 145.50 · 6 = 520.00 · 7 = 135.00
   Order 9 (78.00) is completed but not paid yet. */
INSERT INTO dbo.Payments (ServiceOrderId, ReceivedById, Amount, Method, PaidAt) VALUES
 (1, 2, 112.50, N'Card',         '2026-09-08 11:15'),
 (2, 3, 212.00, N'Cash',         '2026-09-17 16:30'),
 (3, 2, 300.00, N'Cash',         '2026-09-25 15:45'),
 (3, 2, 188.00, N'Card',         '2026-09-29 10:00'),
 (4, 3,  86.00, N'Card',         '2026-10-02 14:10'),
 (5, 2, 145.50, N'BankTransfer', '2026-10-09 12:30'),
 (6, 3, 520.00, N'Card',         '2026-10-17 17:15'),
 (7, 2, 135.00, N'Cash',         '2026-10-20 10:15');
GO

PRINT N'02_seed.sql: sample data inserted.';
SELECT 'Makes' AS TableName, COUNT(*) AS [Rows] FROM dbo.Makes
UNION ALL SELECT 'Models',        COUNT(*) FROM dbo.Models
UNION ALL SELECT 'Customers',     COUNT(*) FROM dbo.Customers
UNION ALL SELECT 'Vehicles',      COUNT(*) FROM dbo.Vehicles
UNION ALL SELECT 'Employees',     COUNT(*) FROM dbo.Employees
UNION ALL SELECT 'ServiceTypes',  COUNT(*) FROM dbo.ServiceTypes
UNION ALL SELECT 'Parts',         COUNT(*) FROM dbo.Parts
UNION ALL SELECT 'ServiceOrders', COUNT(*) FROM dbo.ServiceOrders
UNION ALL SELECT 'OrderServices', COUNT(*) FROM dbo.OrderServices
UNION ALL SELECT 'OrderParts',    COUNT(*) FROM dbo.OrderParts
UNION ALL SELECT 'Payments',      COUNT(*) FROM dbo.Payments;
GO
