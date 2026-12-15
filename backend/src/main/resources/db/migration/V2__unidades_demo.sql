-- Catálogo sintético de demostración (datos inventados).
-- Los usuarios demo NO van aquí: se crean al arrancar con la contraseña de
-- una variable de entorno, para no versionar credenciales ni hashes.
INSERT INTO unidades (codigo, nombre, descripcion, estado) VALUES
  ('LAP-001',  'Laptop Lenovo ThinkPad E14',  'Core i5, 16 GB RAM - Laboratorio 1',   'ACTIVA'),
  ('LAP-002',  'Laptop Lenovo ThinkPad E14',  'Core i5, 16 GB RAM - Laboratorio 1',   'ACTIVA'),
  ('LAP-003',  'Laptop Dell Latitude 3440',   'Core i7, 16 GB RAM - Laboratorio 2',   'FUERA_DE_SERVICIO'),
  ('PROY-001', 'Proyector Epson PowerLite',   '3600 lúmenes, HDMI - Bodega A',        'ACTIVA'),
  ('PROY-002', 'Proyector BenQ MS560',        '4000 lúmenes, HDMI/VGA - Bodega A',    'ACTIVA'),
  ('CAM-001',  'Cámara web Logitech C920',    'Full HD 1080p - Bodega B',             'ACTIVA'),
  ('ARD-001',  'Kit Arduino Uno R3',          'Placa y sensores básicos - Lab 3',     'ACTIVA'),
  ('TAB-001',  'Tablet Samsung Galaxy Tab A', '10.5 pulgadas, 64 GB - Laboratorio 2', 'ACTIVA');
