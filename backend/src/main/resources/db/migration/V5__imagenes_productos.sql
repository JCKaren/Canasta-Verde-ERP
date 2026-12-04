-- Fotos reales de los productos de demostración.
-- Los archivos se sirven desde el frontend: frontend/public/productos/<CODIGO>.jpg
-- (Wikimedia Commons, licencias libres; ver frontend/public/productos/CREDITOS.txt).
-- Solo se asignan a productos que aún no tienen imagen, para no pisar cambios hechos desde la aplicación.
UPDATE producto
SET imagen_url = '/productos/' || codigo || '.jpg'
WHERE imagen_url IS NULL
  AND codigo IN (
    'LAC-001', 'LAC-002', 'LAC-003', 'LAC-004', 'LAC-005',
    'GRA-001', 'GRA-002', 'GRA-003', 'GRA-004', 'GRA-005', 'GRA-006', 'GRA-007',
    'FRU-001', 'FRU-002', 'FRU-003', 'FRU-004', 'FRU-005',
    'CAR-001', 'CAR-002', 'CAR-003', 'CAR-004',
    'ASE-001', 'ASE-002', 'ASE-003', 'ASE-004', 'ASE-005',
    'BEB-001', 'BEB-002', 'BEB-003', 'BEB-004'
  );
