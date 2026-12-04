-- Imagen opcional del producto: URL (http/https o ruta pública del frontend, p. ej. /productos/LAC-001.jpg)
-- o imagen subida por el usuario como data URL (data:image/...;base64,...), redimensionada en el navegador.
ALTER TABLE producto ADD COLUMN imagen_url TEXT;
