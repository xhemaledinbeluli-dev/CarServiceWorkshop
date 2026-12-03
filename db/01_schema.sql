/* =====================================================================
   GarageFlow · Car Service Workshop
   01_schema.sql  -  database, tables and named constraints
   Run order: 01_schema.sql -> 02_seed.sql -> 03_logic.sql
   Can be run again: it drops and re-creates the database.
   ===================================================================== */

USE master;
GO

-- Filtered indexes need these settings (SSMS has them ON, sqlcmd does not)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

IF DB_ID(N'CarServiceDB') IS NOT NULL
BEGIN
    ALTER DATABASE CarServiceDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE CarServiceDB;
END
GO

CREATE DATABASE CarServiceDB;
GO

USE CarServiceDB;
GO

-- Filtered indexes need these settings (SSMS has them ON, sqlcmd does not)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ---------------------------------------------------------------------
   1. Lookup table: car makes (instead of free text "VW", "Volkswagen"...)
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Makes
(
    MakeId      INT IDENTITY(1,1) NOT NULL,
    Name        NVARCHAR(50)      NOT NULL,
    CONSTRAINT PK_Makes      PRIMARY KEY (MakeId),
    CONSTRAINT UQ_Makes_Name UNIQUE (Name)
);
GO

/* ---------------------------------------------------------------------
   2. Models: one make has many models
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Models
(
    ModelId     INT IDENTITY(1,1) NOT NULL,
    MakeId      INT               NOT NULL,
    Name        NVARCHAR(50)      NOT NULL,
    CONSTRAINT PK_Models           PRIMARY KEY (ModelId),
    CONSTRAINT FK_Models_Makes     FOREIGN KEY (MakeId) REFERENCES dbo.Makes (MakeId),
    CONSTRAINT UQ_Models_MakeName  UNIQUE (MakeId, Name)
);
GO

/* ---------------------------------------------------------------------
   3. Customers: the owners who bring their cars to the workshop
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Customers
(
    CustomerId  INT IDENTITY(1,1) NOT NULL,
    FirstName   NVARCHAR(50)      NOT NULL,
    LastName    NVARCHAR(50)      NOT NULL,
    Phone       NVARCHAR(20)      NOT NULL,
    Email       NVARCHAR(255)     NULL,
    Address     NVARCHAR(200)     NULL,
    IsActive    BIT               NOT NULL CONSTRAINT DF_Customers_IsActive  DEFAULT (1),
    CreatedAt   DATETIME2(0)      NOT NULL CONSTRAINT DF_Customers_CreatedAt DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_Customers        PRIMARY KEY (CustomerId),
    CONSTRAINT UQ_Customers_Phone  UNIQUE (Phone),
    CONSTRAINT CK_Customers_Phone  CHECK (LEN(Phone) >= 8 AND Phone NOT LIKE '%[^0-9+ ]%'),
    CONSTRAINT CK_Customers_Email  CHECK (Email IS NULL OR Email LIKE '%_@_%._%')
);
GO

-- Email is optional, but two customers can never share the same email.
-- A filtered unique index allows many NULLs (a UNIQUE constraint would allow only one).
CREATE UNIQUE INDEX UX_Customers_Email ON dbo.Customers (Email) WHERE Email IS NOT NULL;
GO

/* ---------------------------------------------------------------------
   4. Vehicles: one customer owns many vehicles, one model has many vehicles
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Vehicles
(
    VehicleId    INT IDENTITY(1,1) NOT NULL,
    CustomerId   INT               NOT NULL,
    ModelId      INT               NOT NULL,
    PlateNumber  NVARCHAR(15)      NOT NULL,
    VIN          CHAR(17)          NOT NULL,
    [Year]       SMALLINT          NOT NULL,
    FuelType     NVARCHAR(10)      NOT NULL,
    Mileage      INT               NOT NULL CONSTRAINT DF_Vehicles_Mileage DEFAULT (0),
    CONSTRAINT PK_Vehicles             PRIMARY KEY (VehicleId),
    CONSTRAINT FK_Vehicles_Customers   FOREIGN KEY (CustomerId) REFERENCES dbo.Customers (CustomerId),
    CONSTRAINT FK_Vehicles_Models      FOREIGN KEY (ModelId)    REFERENCES dbo.Models (ModelId),
    CONSTRAINT UQ_Vehicles_PlateNumber UNIQUE (PlateNumber),
    CONSTRAINT UQ_Vehicles_VIN         UNIQUE (VIN),
    -- A VIN has exactly 17 characters and never uses the letters I, O or Q
    CONSTRAINT CK_Vehicles_VIN         CHECK (LEN(VIN) = 17 AND VIN NOT LIKE '%[^A-HJ-NPR-Z0-9]%'),
    CONSTRAINT CK_Vehicles_Year        CHECK ([Year] BETWEEN 1980 AND YEAR(GETDATE()) + 1),
    CONSTRAINT CK_Vehicles_FuelType    CHECK (FuelType IN (N'Petrol', N'Diesel', N'Hybrid', N'Electric', N'LPG')),
    CONSTRAINT CK_Vehicles_Mileage     CHECK (Mileage >= 0)
);
GO

/* ---------------------------------------------------------------------
   5. Employees: the people who use the console (Manager, Advisor, Mechanic)
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Employees
(
    EmployeeId      INT IDENTITY(1,1) NOT NULL,
    FirstName       NVARCHAR(50)      NOT NULL,
    LastName        NVARCHAR(50)      NOT NULL,
    Email           NVARCHAR(255)     NOT NULL,
    Phone           NVARCHAR(20)      NULL,
    PasswordHash    NVARCHAR(255)     NOT NULL,
    [Role]          NVARCHAR(20)      NOT NULL,
    Specialization  NVARCHAR(50)      NULL,
    HireDate        DATE              NOT NULL CONSTRAINT DF_Employees_HireDate DEFAULT (CAST(GETDATE() AS DATE)),
    IsActive        BIT               NOT NULL CONSTRAINT DF_Employees_IsActive DEFAULT (1),
    CONSTRAINT PK_Employees        PRIMARY KEY (EmployeeId),
    CONSTRAINT UQ_Employees_Email  UNIQUE (Email),
    CONSTRAINT CK_Employees_Email  CHECK (Email LIKE '%_@_%._%'),
    CONSTRAINT CK_Employees_Role   CHECK ([Role] IN (N'Manager', N'Advisor', N'Mechanic'))
);
GO

/* ---------------------------------------------------------------------
   6. ServiceTypes: catalogue of the work the workshop sells
   --------------------------------------------------------------------- */
CREATE TABLE dbo.ServiceTypes
(
    ServiceTypeId  INT IDENTITY(1,1) NOT NULL,
    Name           NVARCHAR(100)     NOT NULL,
    StandardPrice  DECIMAL(10,2)     NOT NULL,
    StandardHours  DECIMAL(4,1)      NOT NULL,
    IsActive       BIT               NOT NULL CONSTRAINT DF_ServiceTypes_IsActive DEFAULT (1),
    CONSTRAINT PK_ServiceTypes               PRIMARY KEY (ServiceTypeId),
    CONSTRAINT UQ_ServiceTypes_Name          UNIQUE (Name),
    CONSTRAINT CK_ServiceTypes_StandardPrice CHECK (StandardPrice >= 0),
    CONSTRAINT CK_ServiceTypes_StandardHours CHECK (StandardHours > 0)
);
GO

/* ---------------------------------------------------------------------
   7. Parts: spare parts kept in stock
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Parts
(
    PartId         INT IDENTITY(1,1) NOT NULL,
    PartNumber     NVARCHAR(30)      NOT NULL,
    Name           NVARCHAR(100)     NOT NULL,
    UnitPrice      DECIMAL(10,2)     NOT NULL,
    StockQuantity  INT               NOT NULL CONSTRAINT DF_Parts_StockQuantity DEFAULT (0),
    ReorderLevel   INT               NOT NULL CONSTRAINT DF_Parts_ReorderLevel  DEFAULT (5),
    CONSTRAINT PK_Parts               PRIMARY KEY (PartId),
    CONSTRAINT UQ_Parts_PartNumber    UNIQUE (PartNumber),
    CONSTRAINT CK_Parts_UnitPrice     CHECK (UnitPrice >= 0),
    CONSTRAINT CK_Parts_StockQuantity CHECK (StockQuantity >= 0),
    CONSTRAINT CK_Parts_ReorderLevel  CHECK (ReorderLevel >= 0)
);
GO

/* ---------------------------------------------------------------------
   8. ServiceOrders: one visit of one vehicle to the workshop (the "job card")
   --------------------------------------------------------------------- */
CREATE TABLE dbo.ServiceOrders
(
    ServiceOrderId  INT IDENTITY(1,1) NOT NULL,
    VehicleId       INT               NOT NULL,
    AdvisorId       INT               NOT NULL,
    OpenedAt        DATETIME2(0)      NOT NULL CONSTRAINT DF_ServiceOrders_OpenedAt DEFAULT (SYSDATETIME()),
    PromisedDate    DATE              NOT NULL,
    CompletedAt     DATETIME2(0)      NULL,
    [Status]        NVARCHAR(20)      NOT NULL CONSTRAINT DF_ServiceOrders_Status   DEFAULT (N'Open'),
    MileageIn       INT               NOT NULL,
    Complaint       NVARCHAR(500)     NOT NULL,
    CONSTRAINT PK_ServiceOrders              PRIMARY KEY (ServiceOrderId),
    CONSTRAINT FK_ServiceOrders_Vehicles     FOREIGN KEY (VehicleId) REFERENCES dbo.Vehicles (VehicleId),
    CONSTRAINT FK_ServiceOrders_Advisors     FOREIGN KEY (AdvisorId) REFERENCES dbo.Employees (EmployeeId),
    CONSTRAINT CK_ServiceOrders_Status       CHECK ([Status] IN (N'Open', N'InProgress', N'Completed', N'Closed', N'Cancelled')),
    CONSTRAINT CK_ServiceOrders_PromisedDate CHECK (PromisedDate >= CAST(OpenedAt AS DATE)),
    CONSTRAINT CK_ServiceOrders_CompletedAt  CHECK (CompletedAt IS NULL OR CompletedAt >= OpenedAt),
    -- Completed and Closed orders must have a completion time; the others must not
    CONSTRAINT CK_ServiceOrders_StatusDates  CHECK (
          ([Status] IN (N'Completed', N'Closed') AND CompletedAt IS NOT NULL)
       OR ([Status] IN (N'Open', N'InProgress', N'Cancelled') AND CompletedAt IS NULL)),
    CONSTRAINT CK_ServiceOrders_MileageIn    CHECK (MileageIn >= 0)
);
GO

-- Business rule: a vehicle can have only ONE active order (Open, InProgress or Completed-but-not-paid).
CREATE UNIQUE INDEX UX_ServiceOrders_ActiveVehicle
    ON dbo.ServiceOrders (VehicleId)
    WHERE [Status] IN (N'Open', N'InProgress', N'Completed');
GO

/* ---------------------------------------------------------------------
   9. OrderServices: junction ServiceOrders <-> ServiceTypes (labour lines)
   --------------------------------------------------------------------- */
CREATE TABLE dbo.OrderServices
(
    ServiceOrderId  INT            NOT NULL,
    ServiceTypeId   INT            NOT NULL,
    MechanicId      INT            NOT NULL,
    LaborHours      DECIMAL(4,1)   NOT NULL,
    Price           DECIMAL(10,2)  NOT NULL,
    CONSTRAINT PK_OrderServices               PRIMARY KEY (ServiceOrderId, ServiceTypeId),
    CONSTRAINT FK_OrderServices_ServiceOrders FOREIGN KEY (ServiceOrderId) REFERENCES dbo.ServiceOrders (ServiceOrderId),
    CONSTRAINT FK_OrderServices_ServiceTypes  FOREIGN KEY (ServiceTypeId)  REFERENCES dbo.ServiceTypes (ServiceTypeId),
    CONSTRAINT FK_OrderServices_Mechanics     FOREIGN KEY (MechanicId)     REFERENCES dbo.Employees (EmployeeId),
    CONSTRAINT CK_OrderServices_LaborHours    CHECK (LaborHours > 0 AND LaborHours <= 24),
    CONSTRAINT CK_OrderServices_Price         CHECK (Price >= 0)
);
GO

/* ---------------------------------------------------------------------
   10. OrderParts: junction ServiceOrders <-> Parts (parts used)
   --------------------------------------------------------------------- */
CREATE TABLE dbo.OrderParts
(
    ServiceOrderId  INT            NOT NULL,
    PartId          INT            NOT NULL,
    Quantity        INT            NOT NULL,
    UnitPrice       DECIMAL(10,2)  NOT NULL,
    CONSTRAINT PK_OrderParts               PRIMARY KEY (ServiceOrderId, PartId),
    CONSTRAINT FK_OrderParts_ServiceOrders FOREIGN KEY (ServiceOrderId) REFERENCES dbo.ServiceOrders (ServiceOrderId),
    CONSTRAINT FK_OrderParts_Parts         FOREIGN KEY (PartId)         REFERENCES dbo.Parts (PartId),
    CONSTRAINT CK_OrderParts_Quantity      CHECK (Quantity > 0),
    CONSTRAINT CK_OrderParts_UnitPrice     CHECK (UnitPrice >= 0)
);
GO

/* ---------------------------------------------------------------------
   11. Payments: one order can be paid in one or more payments
   --------------------------------------------------------------------- */
CREATE TABLE dbo.Payments
(
    PaymentId       INT IDENTITY(1,1) NOT NULL,
    ServiceOrderId  INT               NOT NULL,
    ReceivedById    INT               NOT NULL,
    Amount          DECIMAL(10,2)     NOT NULL,
    Method          NVARCHAR(20)      NOT NULL,
    PaidAt          DATETIME2(0)      NOT NULL CONSTRAINT DF_Payments_PaidAt DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_Payments               PRIMARY KEY (PaymentId),
    CONSTRAINT FK_Payments_ServiceOrders FOREIGN KEY (ServiceOrderId) REFERENCES dbo.ServiceOrders (ServiceOrderId),
    CONSTRAINT FK_Payments_Employees     FOREIGN KEY (ReceivedById)   REFERENCES dbo.Employees (EmployeeId),
    CONSTRAINT CK_Payments_Amount        CHECK (Amount > 0),
    CONSTRAINT CK_Payments_Method        CHECK (Method IN (N'Cash', N'Card', N'BankTransfer'))
);
GO

/* Indexes on foreign keys that are searched often */
CREATE INDEX IX_Vehicles_CustomerId       ON dbo.Vehicles (CustomerId);
CREATE INDEX IX_ServiceOrders_VehicleId   ON dbo.ServiceOrders (VehicleId);
CREATE INDEX IX_OrderServices_MechanicId  ON dbo.OrderServices (MechanicId);
CREATE INDEX IX_Payments_ServiceOrderId   ON dbo.Payments (ServiceOrderId);
GO

PRINT N'01_schema.sql: CarServiceDB created with 11 tables.';
GO
