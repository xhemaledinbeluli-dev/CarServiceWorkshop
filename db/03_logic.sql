/* =====================================================================
   GarageFlow · Car Service Workshop
   03_logic.sql  -  views, procedures, report queries and demo calls
   Run after 01_schema.sql and 02_seed.sql.

   Contents
     Part 1  Views          vw_ServiceOrderTotals, vw_LowStockParts
     Part 2  CRUD           usp_Customer_Create / GetById / Search / Update / Delete
     Part 3  Business       usp_ServiceOrder_Open      (UC-01, transaction)
                            usp_ServiceOrder_AddService
                            usp_ServiceOrder_AddPart   (UC-02, transaction)
                            usp_ServiceOrder_Complete
                            usp_Payment_Record         (UC-03, transaction)
     Part 4  Report queries R1 - R5
     Part 5  Demo EXEC calls (the last ones are EXPECTED TO FAIL)

   Error numbers: 5000x customers · 5001x opening an order ·
                  5002x services and parts · 5003x payments
   ===================================================================== */

USE CarServiceDB;
GO

-- Filtered indexes need these settings (SSMS has them ON, sqlcmd does not)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* =====================================================================
   PART 1 · VIEWS
   ===================================================================== */

-- vw_ServiceOrderTotals: one row per service order with vehicle, customer,
-- labour total, parts total, grand total, amount paid and open balance.
-- Totals are aggregated in derived tables first, so the joins never
-- multiply rows (an order with 3 parts and 2 payments stays 1 row).
CREATE OR ALTER VIEW dbo.vw_ServiceOrderTotals
AS
SELECT
    so.ServiceOrderId,
    so.[Status],
    so.OpenedAt,
    so.PromisedDate,
    so.CompletedAt,
    v.VehicleId,
    v.PlateNumber,
    mk.Name + N' ' + md.Name                              AS Vehicle,
    c.CustomerId,
    c.FirstName + N' ' + c.LastName                       AS Customer,
    c.Phone,
    ISNULL(l.LaborTotal, 0)                               AS LaborTotal,
    ISNULL(p.PartsTotal, 0)                               AS PartsTotal,
    ISNULL(l.LaborTotal, 0) + ISNULL(p.PartsTotal, 0)     AS Total,
    ISNULL(pay.Paid, 0)                                   AS Paid,
    ISNULL(l.LaborTotal, 0) + ISNULL(p.PartsTotal, 0)
        - ISNULL(pay.Paid, 0)                             AS Balance
FROM dbo.ServiceOrders AS so
JOIN dbo.Vehicles      AS v  ON v.VehicleId   = so.VehicleId
JOIN dbo.Models        AS md ON md.ModelId    = v.ModelId
JOIN dbo.Makes         AS mk ON mk.MakeId     = md.MakeId
JOIN dbo.Customers     AS c  ON c.CustomerId  = v.CustomerId
LEFT JOIN (SELECT ServiceOrderId, SUM(Price) AS LaborTotal
           FROM dbo.OrderServices GROUP BY ServiceOrderId) AS l
       ON l.ServiceOrderId = so.ServiceOrderId
LEFT JOIN (SELECT ServiceOrderId, SUM(Quantity * UnitPrice) AS PartsTotal
           FROM dbo.OrderParts GROUP BY ServiceOrderId) AS p
       ON p.ServiceOrderId = so.ServiceOrderId
LEFT JOIN (SELECT ServiceOrderId, SUM(Amount) AS Paid
           FROM dbo.Payments GROUP BY ServiceOrderId) AS pay
       ON pay.ServiceOrderId = so.ServiceOrderId;
GO

-- vw_LowStockParts: parts at or below their reorder level, with a
-- suggested order quantity (fill the shelf up to twice the reorder level).
CREATE OR ALTER VIEW dbo.vw_LowStockParts
AS
SELECT
    PartId,
    PartNumber,
    Name,
    StockQuantity,
    ReorderLevel,
    ReorderLevel * 2 - StockQuantity AS SuggestedOrderQty,
    CASE WHEN StockQuantity = 0 THEN N'Out of stock' ELSE N'Low' END AS StockStatus
FROM dbo.Parts
WHERE StockQuantity <= ReorderLevel;
GO

/* =====================================================================
   PART 2 · CRUD PROCEDURES FOR Customers
   ===================================================================== */

-- CREATE: FR-01, FR-02
CREATE OR ALTER PROCEDURE dbo.usp_Customer_Create
    @FirstName     NVARCHAR(50),
    @LastName      NVARCHAR(50),
    @Phone         NVARCHAR(20),
    @Email         NVARCHAR(255) = NULL,
    @Address       NVARCHAR(200) = NULL,
    @NewCustomerId INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;

    SET @FirstName = NULLIF(LTRIM(RTRIM(@FirstName)), N'');
    SET @LastName  = NULLIF(LTRIM(RTRIM(@LastName)),  N'');
    SET @Phone     = NULLIF(LTRIM(RTRIM(@Phone)),     N'');
    SET @Email     = NULLIF(LTRIM(RTRIM(@Email)),     N'');

    IF @FirstName IS NULL THROW 50001, N'First name is required.', 1;
    IF @LastName  IS NULL THROW 50002, N'Last name is required.', 1;
    IF @Phone     IS NULL THROW 50003, N'Phone is required.', 1;
    IF EXISTS (SELECT 1 FROM dbo.Customers WHERE Phone = @Phone)
        THROW 50004, N'A customer with this phone number already exists.', 1;
    IF @Email IS NOT NULL AND EXISTS (SELECT 1 FROM dbo.Customers WHERE Email = @Email)
        THROW 50005, N'A customer with this email already exists.', 1;

    INSERT INTO dbo.Customers (FirstName, LastName, Phone, Email, Address)
    VALUES (@FirstName, @LastName, @Phone, @Email, @Address);

    SET @NewCustomerId = SCOPE_IDENTITY();
END;
GO

-- READ one
CREATE OR ALTER PROCEDURE dbo.usp_Customer_GetById
    @CustomerId INT
AS
BEGIN
    SET NOCOUNT ON;

    IF NOT EXISTS (SELECT 1 FROM dbo.Customers WHERE CustomerId = @CustomerId)
        THROW 50006, N'Customer not found.', 1;

    SELECT CustomerId, FirstName, LastName, Phone, Email, Address, IsActive, CreatedAt
    FROM dbo.Customers
    WHERE CustomerId = @CustomerId;

    -- the customer's vehicles, so the advisor sees everything on one screen
    SELECT v.VehicleId, v.PlateNumber, mk.Name AS Make, md.Name AS Model, v.[Year], v.Mileage
    FROM dbo.Vehicles AS v
    JOIN dbo.Models   AS md ON md.ModelId = v.ModelId
    JOIN dbo.Makes    AS mk ON mk.MakeId  = md.MakeId
    WHERE v.CustomerId = @CustomerId;
END;
GO

-- READ many (search by name, phone or email; NULL = all active customers)
CREATE OR ALTER PROCEDURE dbo.usp_Customer_Search
    @Text            NVARCHAR(100) = NULL,
    @IncludeInactive BIT = 0
AS
BEGIN
    SET NOCOUNT ON;

    SELECT CustomerId, FirstName, LastName, Phone, Email, IsActive
    FROM dbo.Customers
    WHERE (@IncludeInactive = 1 OR IsActive = 1)
      AND (@Text IS NULL
           OR FirstName + N' ' + LastName LIKE N'%' + @Text + N'%'
           OR Phone LIKE N'%' + @Text + N'%'
           OR Email LIKE N'%' + @Text + N'%')
    ORDER BY LastName, FirstName;
END;
GO

-- UPDATE
CREATE OR ALTER PROCEDURE dbo.usp_Customer_Update
    @CustomerId INT,
    @FirstName  NVARCHAR(50),
    @LastName   NVARCHAR(50),
    @Phone      NVARCHAR(20),
    @Email      NVARCHAR(255) = NULL,
    @Address    NVARCHAR(200) = NULL,
    @IsActive   BIT = 1
AS
BEGIN
    SET NOCOUNT ON;

    SET @Email = NULLIF(LTRIM(RTRIM(@Email)), N'');

    IF NOT EXISTS (SELECT 1 FROM dbo.Customers WHERE CustomerId = @CustomerId)
        THROW 50006, N'Customer not found.', 1;
    IF NULLIF(LTRIM(RTRIM(@FirstName)), N'') IS NULL THROW 50001, N'First name is required.', 1;
    IF NULLIF(LTRIM(RTRIM(@LastName)),  N'') IS NULL THROW 50002, N'Last name is required.', 1;
    IF NULLIF(LTRIM(RTRIM(@Phone)),     N'') IS NULL THROW 50003, N'Phone is required.', 1;
    IF EXISTS (SELECT 1 FROM dbo.Customers WHERE Phone = @Phone AND CustomerId <> @CustomerId)
        THROW 50004, N'A customer with this phone number already exists.', 1;
    IF @Email IS NOT NULL AND EXISTS (SELECT 1 FROM dbo.Customers WHERE Email = @Email AND CustomerId <> @CustomerId)
        THROW 50005, N'A customer with this email already exists.', 1;

    UPDATE dbo.Customers
    SET FirstName = LTRIM(RTRIM(@FirstName)),
        LastName  = LTRIM(RTRIM(@LastName)),
        Phone     = LTRIM(RTRIM(@Phone)),
        Email     = @Email,
        Address   = @Address,
        IsActive  = @IsActive
    WHERE CustomerId = @CustomerId;
END;
GO

-- DELETE: a customer with vehicles has history, so they are only deactivated.
-- A customer without any vehicle is really deleted.
CREATE OR ALTER PROCEDURE dbo.usp_Customer_Delete
    @CustomerId INT
AS
BEGIN
    SET NOCOUNT ON;

    IF NOT EXISTS (SELECT 1 FROM dbo.Customers WHERE CustomerId = @CustomerId)
        THROW 50006, N'Customer not found.', 1;

    IF EXISTS (SELECT 1 FROM dbo.Vehicles WHERE CustomerId = @CustomerId)
    BEGIN
        UPDATE dbo.Customers SET IsActive = 0 WHERE CustomerId = @CustomerId;
        PRINT N'Customer has vehicles and service history: deactivated, not deleted.';
    END
    ELSE
    BEGIN
        DELETE FROM dbo.Customers WHERE CustomerId = @CustomerId;
        PRINT N'Customer deleted.';
    END
END;
GO

/* =====================================================================
   PART 3 · BUSINESS PROCEDURES
   ===================================================================== */

-- UC-01 · Open a service order (FR-04)
-- Checks: complaint given, vehicle exists, owner active, advisor allowed,
-- no other active order, mileage not lower than last time, promised date
-- not in the past. Inserts the order AND updates the vehicle's mileage in
-- one transaction: either both happen or neither.
CREATE OR ALTER PROCEDURE dbo.usp_ServiceOrder_Open
    @VehicleId          INT,
    @AdvisorId          INT,
    @MileageIn          INT,
    @Complaint          NVARCHAR(500),
    @PromisedDate       DATE = NULL,          -- NULL = today
    @NewServiceOrderId  INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @Msg NVARCHAR(300), @LastMileage INT, @OwnerActive BIT, @ActiveOrderId INT;
    SET @PromisedDate = ISNULL(@PromisedDate, CAST(GETDATE() AS DATE));

    BEGIN TRY
        IF NULLIF(LTRIM(RTRIM(@Complaint)), N'') IS NULL
            THROW 50010, N'Describe the customer''s complaint.', 1;

        IF NOT EXISTS (SELECT 1 FROM dbo.Employees
                       WHERE EmployeeId = @AdvisorId AND IsActive = 1 AND [Role] IN (N'Advisor', N'Manager'))
            THROW 50011, N'Only an active advisor or manager can open a service order.', 1;

        IF @PromisedDate < CAST(GETDATE() AS DATE)
            THROW 50012, N'The promised date cannot be in the past.', 1;

        BEGIN TRANSACTION;

        SELECT @LastMileage = v.Mileage, @OwnerActive = c.IsActive
        FROM dbo.Vehicles  AS v WITH (UPDLOCK)
        JOIN dbo.Customers AS c ON c.CustomerId = v.CustomerId
        WHERE v.VehicleId = @VehicleId;

        IF @LastMileage IS NULL
            THROW 50013, N'Vehicle not found.', 1;

        IF @OwnerActive = 0
            THROW 50014, N'The owner of this vehicle is inactive. Reactivate the customer first.', 1;

        SELECT @ActiveOrderId = ServiceOrderId
        FROM dbo.ServiceOrders
        WHERE VehicleId = @VehicleId AND [Status] IN (N'Open', N'InProgress', N'Completed');

        IF @ActiveOrderId IS NOT NULL
        BEGIN
            SET @Msg = CONCAT(N'This vehicle already has an active service order (#', @ActiveOrderId, N').');
            THROW 50015, @Msg, 1;
        END

        IF @MileageIn < @LastMileage
        BEGIN
            SET @Msg = CONCAT(N'Mileage cannot be lower than the last recorded mileage (', @LastMileage, N' km).');
            THROW 50016, @Msg, 1;
        END

        INSERT INTO dbo.ServiceOrders (VehicleId, AdvisorId, PromisedDate, MileageIn, Complaint)
        VALUES (@VehicleId, @AdvisorId, @PromisedDate, @MileageIn, LTRIM(RTRIM(@Complaint)));

        SET @NewServiceOrderId = SCOPE_IDENTITY();

        UPDATE dbo.Vehicles SET Mileage = @MileageIn WHERE VehicleId = @VehicleId;

        COMMIT TRANSACTION;

        SELECT ServiceOrderId, PlateNumber, Vehicle, Customer, [Status], PromisedDate
        FROM dbo.vw_ServiceOrderTotals
        WHERE ServiceOrderId = @NewServiceOrderId;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO

-- Add a labour line to an order (FR-05). Price defaults to the catalogue price.
CREATE OR ALTER PROCEDURE dbo.usp_ServiceOrder_AddService
    @ServiceOrderId INT,
    @ServiceTypeId  INT,
    @MechanicId     INT,
    @LaborHours     DECIMAL(4,1),
    @Price          DECIMAL(10,2) = NULL
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @Status NVARCHAR(20), @StdPrice DECIMAL(10,2), @Msg NVARCHAR(300);

    SELECT @Status = [Status] FROM dbo.ServiceOrders WHERE ServiceOrderId = @ServiceOrderId;
    IF @Status IS NULL THROW 50020, N'Service order not found.', 1;
    IF @Status NOT IN (N'Open', N'InProgress')
    BEGIN
        SET @Msg = CONCAT(N'Work can only be added to an open order (this order is ', @Status, N').');
        THROW 50021, @Msg, 1;
    END

    SELECT @StdPrice = StandardPrice FROM dbo.ServiceTypes WHERE ServiceTypeId = @ServiceTypeId AND IsActive = 1;
    IF @StdPrice IS NULL THROW 50022, N'Service type not found or no longer offered.', 1;

    IF NOT EXISTS (SELECT 1 FROM dbo.Employees WHERE EmployeeId = @MechanicId AND [Role] = N'Mechanic' AND IsActive = 1)
        THROW 50023, N'The chosen employee is not an active mechanic.', 1;

    IF @LaborHours IS NULL OR @LaborHours <= 0 OR @LaborHours > 24
        THROW 50024, N'Labour hours must be between 0.1 and 24.', 1;

    IF EXISTS (SELECT 1 FROM dbo.OrderServices WHERE ServiceOrderId = @ServiceOrderId AND ServiceTypeId = @ServiceTypeId)
        THROW 50025, N'This service is already on the order.', 1;

    INSERT INTO dbo.OrderServices (ServiceOrderId, ServiceTypeId, MechanicId, LaborHours, Price)
    VALUES (@ServiceOrderId, @ServiceTypeId, @MechanicId, @LaborHours, ISNULL(@Price, @StdPrice));

    UPDATE dbo.ServiceOrders SET [Status] = N'InProgress'
    WHERE ServiceOrderId = @ServiceOrderId AND [Status] = N'Open';
END;
GO

-- UC-02 · Record a part used on an order (FR-06)
-- In ONE transaction: lock the part row, check the stock, reduce the stock,
-- add the part to the order (or raise its quantity) at today's price.
-- UPDLOCK stops two mechanics from taking the last part at the same time.
CREATE OR ALTER PROCEDURE dbo.usp_ServiceOrder_AddPart
    @ServiceOrderId INT,
    @PartId         INT,
    @Quantity       INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @Status NVARCHAR(20), @Stock INT, @Price DECIMAL(10,2),
            @PartName NVARCHAR(100), @Msg NVARCHAR(300);

    BEGIN TRY
        IF @Quantity IS NULL OR @Quantity <= 0
            THROW 50026, N'Quantity must be greater than 0.', 1;

        BEGIN TRANSACTION;

        SELECT @Status = [Status]
        FROM dbo.ServiceOrders WITH (UPDLOCK)
        WHERE ServiceOrderId = @ServiceOrderId;

        IF @Status IS NULL THROW 50020, N'Service order not found.', 1;
        IF @Status NOT IN (N'Open', N'InProgress')
        BEGIN
            SET @Msg = CONCAT(N'Parts can only be added to an open order (this order is ', @Status, N').');
            THROW 50021, @Msg, 1;
        END

        SELECT @Stock = StockQuantity, @Price = UnitPrice, @PartName = Name
        FROM dbo.Parts WITH (UPDLOCK, ROWLOCK)
        WHERE PartId = @PartId;

        IF @Stock IS NULL THROW 50027, N'Part not found.', 1;

        IF @Stock < @Quantity
        BEGIN
            SET @Msg = CONCAT(N'Not enough stock for "', @PartName, N'": only ', @Stock, N' left.');
            THROW 50028, @Msg, 1;
        END

        UPDATE dbo.Parts
        SET StockQuantity = StockQuantity - @Quantity
        WHERE PartId = @PartId;

        IF EXISTS (SELECT 1 FROM dbo.OrderParts WHERE ServiceOrderId = @ServiceOrderId AND PartId = @PartId)
            UPDATE dbo.OrderParts
            SET Quantity = Quantity + @Quantity
            WHERE ServiceOrderId = @ServiceOrderId AND PartId = @PartId;
        ELSE
            INSERT INTO dbo.OrderParts (ServiceOrderId, PartId, Quantity, UnitPrice)
            VALUES (@ServiceOrderId, @PartId, @Quantity, @Price);

        UPDATE dbo.ServiceOrders SET [Status] = N'InProgress'
        WHERE ServiceOrderId = @ServiceOrderId AND [Status] = N'Open';

        COMMIT TRANSACTION;

        SELECT @PartName AS Part, @Quantity AS AddedQty, @Stock - @Quantity AS StockLeft;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO

-- Mark the work as finished; the car is ready to be picked up and paid.
CREATE OR ALTER PROCEDURE dbo.usp_ServiceOrder_Complete
    @ServiceOrderId INT
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @Status NVARCHAR(20), @Msg NVARCHAR(300);

    SELECT @Status = [Status] FROM dbo.ServiceOrders WHERE ServiceOrderId = @ServiceOrderId;
    IF @Status IS NULL THROW 50020, N'Service order not found.', 1;
    IF @Status NOT IN (N'Open', N'InProgress')
    BEGIN
        SET @Msg = CONCAT(N'Only an open order can be completed (this order is ', @Status, N').');
        THROW 50029, @Msg, 1;
    END
    IF NOT EXISTS (SELECT 1 FROM dbo.OrderServices WHERE ServiceOrderId = @ServiceOrderId)
        THROW 50030, N'An order without any service cannot be completed.', 1;

    -- A free order (for example a warranty repair) has nothing to pay, so it is
    -- closed at once. A payment must be more than 0, so it could never close it.
    DECLARE @Total DECIMAL(10,2);
    SELECT @Total = Total FROM dbo.vw_ServiceOrderTotals WHERE ServiceOrderId = @ServiceOrderId;

    UPDATE dbo.ServiceOrders
    SET [Status] = CASE WHEN @Total = 0 THEN N'Closed' ELSE N'Completed' END,
        CompletedAt = SYSDATETIME()
    WHERE ServiceOrderId = @ServiceOrderId;

    SELECT ServiceOrderId, Customer, Phone, LaborTotal, PartsTotal, Total
    FROM dbo.vw_ServiceOrderTotals
    WHERE ServiceOrderId = @ServiceOrderId;
END;
GO

-- UC-03 · Take a payment and close the order (FR-07)
-- Only completed orders can be paid; a payment can never be higher than
-- the open balance. When the balance reaches 0 the order becomes Closed.
CREATE OR ALTER PROCEDURE dbo.usp_Payment_Record
    @ServiceOrderId INT,
    @Amount         DECIMAL(10,2),
    @Method         NVARCHAR(20),
    @ReceivedById   INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @Status NVARCHAR(20), @Balance DECIMAL(10,2), @Msg NVARCHAR(300);

    BEGIN TRY
        IF @Amount IS NULL OR @Amount <= 0
            THROW 50031, N'The amount must be greater than 0.', 1;
        IF @Method NOT IN (N'Cash', N'Card', N'BankTransfer') OR @Method IS NULL
            THROW 50032, N'Payment method must be Cash, Card or BankTransfer.', 1;
        IF NOT EXISTS (SELECT 1 FROM dbo.Employees
                       WHERE EmployeeId = @ReceivedById AND IsActive = 1 AND [Role] IN (N'Advisor', N'Manager'))
            THROW 50033, N'Only an active advisor or manager can take payments.', 1;

        BEGIN TRANSACTION;

        SELECT @Status = [Status]
        FROM dbo.ServiceOrders WITH (UPDLOCK)
        WHERE ServiceOrderId = @ServiceOrderId;

        IF @Status IS NULL THROW 50020, N'Service order not found.', 1;
        IF @Status <> N'Completed'
        BEGIN
            SET @Msg = CONCAT(N'Only a completed order can be paid (this order is ', @Status, N').');
            THROW 50034, @Msg, 1;
        END

        SELECT @Balance = Balance FROM dbo.vw_ServiceOrderTotals WHERE ServiceOrderId = @ServiceOrderId;

        IF @Amount > @Balance
        BEGIN
            SET @Msg = CONCAT(N'The amount is higher than the open balance (', FORMAT(@Balance, 'N2'), N' €).');
            THROW 50035, @Msg, 1;
        END

        INSERT INTO dbo.Payments (ServiceOrderId, ReceivedById, Amount, Method)
        VALUES (@ServiceOrderId, @ReceivedById, @Amount, @Method);

        IF @Amount = @Balance
            UPDATE dbo.ServiceOrders SET [Status] = N'Closed' WHERE ServiceOrderId = @ServiceOrderId;

        COMMIT TRANSACTION;

        SELECT ServiceOrderId, [Status], Total, Paid, Balance
        FROM dbo.vw_ServiceOrderTotals
        WHERE ServiceOrderId = @ServiceOrderId;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO

/* =====================================================================
   PART 4 · REPORT QUERIES
   ===================================================================== */

-- R1 (LEFT JOIN) · How many vehicles and service orders does each customer
--    have, and how much have they spent? Customers who never came are
--    included with 0, which is why LEFT JOIN is used.
SELECT
    c.CustomerId,
    c.FirstName + N' ' + c.LastName      AS Customer,
    c.Phone,
    COUNT(DISTINCT v.VehicleId)          AS Vehicles,
    COUNT(DISTINCT t.ServiceOrderId)     AS ServiceOrders,
    ISNULL(SUM(t.Paid), 0)               AS TotalPaid
FROM dbo.Customers AS c
LEFT JOIN dbo.Vehicles AS v              ON v.CustomerId = c.CustomerId
LEFT JOIN dbo.vw_ServiceOrderTotals AS t ON t.VehicleId  = v.VehicleId
GROUP BY c.CustomerId, c.FirstName, c.LastName, c.Phone
ORDER BY TotalPaid DESC, Customer;
GO

-- R2 (GROUP BY + HAVING) · Which mechanics have logged at least 2 hours of
--    work on orders that were not cancelled, and how much labour did they bill?
SELECT
    e.EmployeeId,
    e.FirstName + N' ' + e.LastName   AS Mechanic,
    e.Specialization,
    COUNT(*)                          AS Jobs,
    SUM(os.LaborHours)                AS Hours,
    SUM(os.Price)                     AS LaborBilled
FROM dbo.OrderServices AS os
JOIN dbo.Employees     AS e  ON e.EmployeeId      = os.MechanicId
JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = os.ServiceOrderId
WHERE so.[Status] <> N'Cancelled'
GROUP BY e.EmployeeId, e.FirstName, e.LastName, e.Specialization
HAVING SUM(os.LaborHours) >= 2
ORDER BY Hours DESC;
GO

-- R3 (CTE + subquery) · Which finished orders cost more than the average
--    finished order, and by how much?
WITH Finished AS
(
    SELECT ServiceOrderId, PlateNumber, Vehicle, Customer, Total
    FROM dbo.vw_ServiceOrderTotals
    WHERE [Status] IN (N'Completed', N'Closed')
)
SELECT
    f.ServiceOrderId, f.PlateNumber, f.Vehicle, f.Customer, f.Total,
    a.AverageTotal,
    f.Total - a.AverageTotal AS AboveAverageBy
FROM Finished AS f
CROSS JOIN (SELECT CAST(AVG(Total) AS DECIMAL(10,2)) AS AverageTotal FROM Finished) AS a
WHERE f.Total > (SELECT AVG(Total) FROM Finished)
ORDER BY f.Total DESC;
GO

-- R4 (window functions) · Which parts bring in the most money? Ranks every
--    part that was used, shows its share of all parts revenue and the
--    running total from the best part down.
WITH PartRevenue AS
(
    SELECT p.PartNumber, p.Name,
           SUM(op.Quantity)               AS UnitsUsed,
           SUM(op.Quantity * op.UnitPrice) AS Revenue
    FROM dbo.OrderParts    AS op
    JOIN dbo.Parts         AS p  ON p.PartId          = op.PartId
    JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = op.ServiceOrderId
    WHERE so.[Status] <> N'Cancelled'
    GROUP BY p.PartNumber, p.Name
)
SELECT
    RANK() OVER (ORDER BY Revenue DESC)                                  AS [Rank],
    PartNumber, Name, UnitsUsed, Revenue,
    CAST(100.0 * Revenue / SUM(Revenue) OVER () AS DECIMAL(5,1))         AS SharePercent,
    SUM(Revenue) OVER (ORDER BY Revenue DESC, PartNumber
                       ROWS UNBOUNDED PRECEDING)                          AS RunningTotal
FROM PartRevenue
ORDER BY [Rank], PartNumber;
GO

-- R5 (JOIN) · Which cars are late? Active orders whose promised date has
--    passed, with the customer's phone so the advisor can call them.
SELECT
    t.ServiceOrderId,
    t.PlateNumber,
    t.Vehicle,
    t.Customer,
    t.Phone,
    t.[Status],
    t.PromisedDate,
    DATEDIFF(DAY, t.PromisedDate, CAST(GETDATE() AS DATE)) AS DaysLate,
    a.FirstName + N' ' + a.LastName                        AS Advisor
FROM dbo.vw_ServiceOrderTotals AS t
JOIN dbo.ServiceOrders AS so ON so.ServiceOrderId = t.ServiceOrderId
JOIN dbo.Employees     AS a  ON a.EmployeeId      = so.AdvisorId
WHERE t.[Status] IN (N'Open', N'InProgress')
  AND t.PromisedDate < CAST(GETDATE() AS DATE)
ORDER BY DaysLate DESC;
GO

/* =====================================================================
   PART 5 · DEMO EXEC CALLS
   ===================================================================== */

-- Views
SELECT * FROM dbo.vw_ServiceOrderTotals ORDER BY ServiceOrderId;
SELECT * FROM dbo.vw_LowStockParts ORDER BY StockQuantity;
GO

-- CRUD on Customers
DECLARE @NewCustomerId INT;
EXEC dbo.usp_Customer_Create
     @FirstName = N'Rinor', @LastName = N'Demaj',
     @Phone = N'+383 44 777 111', @Email = N'rinor.demaj@example.com',
     @NewCustomerId = @NewCustomerId OUTPUT;
PRINT CONCAT(N'New customer id: ', @NewCustomerId);
EXEC dbo.usp_Customer_Update
     @CustomerId = @NewCustomerId, @FirstName = N'Rinor', @LastName = N'Demaj',
     @Phone = N'+383 44 777 111', @Email = N'rinor.demaj@example.com',
     @Address = N'Rr. Nëna Terezë 20, Prishtinë';
EXEC dbo.usp_Customer_GetById @CustomerId = @NewCustomerId;
EXEC dbo.usp_Customer_Search @Text = N'Demaj';
EXEC dbo.usp_Customer_Delete @CustomerId = @NewCustomerId;   -- no vehicles: really deleted
GO

-- The whole life of one service order: open -> work -> parts -> complete -> pay
DECLARE @OrderId INT;
EXEC dbo.usp_ServiceOrder_Open
     @VehicleId = 7, @AdvisorId = 2, @MileageIn = 103400,
     @Complaint = N'Yearly service.', @NewServiceOrderId = @OrderId OUTPUT;
EXEC dbo.usp_ServiceOrder_AddService @ServiceOrderId = @OrderId, @ServiceTypeId = 1, @MechanicId = 4, @LaborHours = 0.5;
EXEC dbo.usp_ServiceOrder_AddPart    @ServiceOrderId = @OrderId, @PartId = 1, @Quantity = 1;
EXEC dbo.usp_ServiceOrder_AddPart    @ServiceOrderId = @OrderId, @PartId = 2, @Quantity = 5;
EXEC dbo.usp_ServiceOrder_Complete   @ServiceOrderId = @OrderId;
EXEC dbo.usp_Payment_Record          @ServiceOrderId = @OrderId, @Amount = 98.50, @Method = N'Card', @ReceivedById = 2;
GO

-- Order 9 is completed but unpaid: a partial payment keeps it Completed
EXEC dbo.usp_Payment_Record @ServiceOrderId = 9, @Amount = 50.00, @Method = N'Cash', @ReceivedById = 3;
GO

-- Expected failures caught with TRY...CATCH, so the script can show several
BEGIN TRY
    DECLARE @X INT;
    -- vehicle 5 still has order 9 (Completed, not fully paid)
    EXEC dbo.usp_ServiceOrder_Open @VehicleId = 5, @AdvisorId = 2, @MileageIn = 65000,
         @Complaint = N'Oil change.', @NewServiceOrderId = @X OUTPUT;
END TRY
BEGIN CATCH
    PRINT CONCAT(N'Expected error ', ERROR_NUMBER(), N': ', ERROR_MESSAGE());
END CATCH;

BEGIN TRY
    -- only 28 € are still open on order 9
    EXEC dbo.usp_Payment_Record @ServiceOrderId = 9, @Amount = 100.00, @Method = N'Card', @ReceivedById = 3;
END TRY
BEGIN CATCH
    PRINT CONCAT(N'Expected error ', ERROR_NUMBER(), N': ', ERROR_MESSAGE());
END CATCH;

BEGIN TRY
    DECLARE @Y INT;
    -- duplicate phone number
    EXEC dbo.usp_Customer_Create @FirstName = N'Test', @LastName = N'Duplicate',
         @Phone = N'+383 44 123 401', @NewCustomerId = @Y OUTPUT;
END TRY
BEGIN CATCH
    PRINT CONCAT(N'Expected error ', ERROR_NUMBER(), N': ', ERROR_MESSAGE());
END CATCH;
GO

-- EXPECTED TO FAIL (shown as a red error message in SSMS):
-- the clutch kit (part 9) is out of stock, so the transaction is rolled back
-- and nothing changes: no OrderParts row, stock stays 0.
EXEC dbo.usp_ServiceOrder_AddPart @ServiceOrderId = 10, @PartId = 9, @Quantity = 1;
GO

-- Proof that the failed call changed nothing
SELECT PartId, Name, StockQuantity FROM dbo.Parts WHERE PartId = 9;
SELECT * FROM dbo.OrderParts WHERE ServiceOrderId = 10;
GO
