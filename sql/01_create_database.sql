-- Run in SQL Server Management Studio (SSMS) with a suitable SQL Server login.
-- Does not remove existing data. The login needs CREATE DATABASE permission
-- only if fleetdb does not exist; otherwise a teacher/admin can create it.
USE master;
GO
IF DB_ID(N'fleetdb') IS NULL
BEGIN
    EXEC(N'CREATE DATABASE fleetdb');
END;
GO
USE fleetdb;
GO
IF OBJECT_ID(N'dbo.vehicles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.vehicles (
        id INT IDENTITY(1,1) NOT NULL,
        registration_number NVARCHAR(20) NOT NULL,
        brand NVARCHAR(40) NOT NULL,
        model NVARCHAR(60) NOT NULL,
        production_year INT NOT NULL,
        mileage_km INT NOT NULL,
        CONSTRAINT PK_vehicles PRIMARY KEY (id),
        CONSTRAINT UQ_vehicles_registration UNIQUE (registration_number),
        CONSTRAINT CK_vehicles_registration CHECK
            (LEN(LTRIM(RTRIM(registration_number))) > 0),
        CONSTRAINT CK_vehicles_brand CHECK (LEN(LTRIM(RTRIM(brand))) > 0),
        CONSTRAINT CK_vehicles_model CHECK (LEN(LTRIM(RTRIM(model))) > 0),
        CONSTRAINT CK_vehicles_year CHECK (production_year BETWEEN 1900 AND 2100),
        CONSTRAINT CK_vehicles_mileage CHECK (mileage_km >= 0)
    );
END;
GO
