-- Optional, fictional demonstration data. Run AFTER 01_create_database.sql.
-- Existing registration numbers are skipped; existing rows are not changed.
USE fleetdb;
GO
INSERT INTO dbo.vehicles
    (registration_number, brand, model, production_year, mileage_km)
SELECT sample.registration_number, sample.brand, sample.model,
       sample.production_year, sample.mileage_km
FROM (VALUES
    (N'E1234AB', N'Volvo', N'FH 460', 2020, 480000),
    (N'E5678BC', N'MAN', N'TGX 18.470', 2021, 350000),
    (N'CB9012DE', N'Mercedes-Benz', N'Actros 1845', 2019, 620000)
) AS sample(registration_number, brand, model, production_year, mileage_km)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.vehicles AS existing
    WHERE existing.registration_number = sample.registration_number
);
GO
SELECT id, registration_number, brand, model, production_year, mileage_km
FROM dbo.vehicles ORDER BY id;
GO
