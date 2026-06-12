-- Minimal, safe SQL seed for local testing
-- Creates schema infoip and two tables with permissive constraints
-- and inserts 40 rows into each table. Types use inet and macaddr to
-- better match production-like setups while avoiding NOT NULL traps.

-- Create schema
CREATE SCHEMA IF NOT EXISTS infoip;

-- Table: infoip.listaip
-- Columns: id, ip (inet), mac (macaddr, nullable), descripcion (text, nullable),
-- created_at / updated_at timestamps with defaults.
CREATE TABLE IF NOT EXISTS infoip.listaip (
    id SERIAL PRIMARY KEY,
    ip inet NOT NULL,
    mac macaddr,
    descripcion TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);

-- Insert 40 rows into listaip. Use valid inet and macaddr literals.
INSERT INTO infoip.listaip (ip, mac, descripcion) VALUES
('10.0.0.1'::inet, '02:00:00:00:00:01'::macaddr, 'Sample row 1'),
('10.0.0.2'::inet, '02:00:00:00:00:02'::macaddr, 'Sample row 2'),
('10.0.0.3'::inet, '02:00:00:00:00:03'::macaddr, 'Sample row 3'),
('10.0.0.4'::inet, '02:00:00:00:00:04'::macaddr, 'Sample row 4'),
('10.0.0.5'::inet, '02:00:00:00:00:05'::macaddr, 'Sample row 5'),
('10.0.0.6'::inet, '02:00:00:00:00:06'::macaddr, 'Sample row 6'),
('10.0.0.7'::inet, '02:00:00:00:00:07'::macaddr, 'Sample row 7'),
('10.0.0.8'::inet, '02:00:00:00:00:08'::macaddr, 'Sample row 8'),
('10.0.0.9'::inet, '02:00:00:00:00:09'::macaddr, 'Sample row 9'),
('10.0.0.10'::inet, '02:00:00:00:00:0a'::macaddr, 'Sample row 10'),
('10.0.1.1'::inet, '02:00:00:00:00:0b'::macaddr, 'Sample row 11'),
('10.0.1.2'::inet, '02:00:00:00:00:0c'::macaddr, 'Sample row 12'),
('10.0.1.3'::inet, '02:00:00:00:00:0d'::macaddr, 'Sample row 13'),
('10.0.1.4'::inet, '02:00:00:00:00:0e'::macaddr, 'Sample row 14'),
('10.0.1.5'::inet, '02:00:00:00:00:0f'::macaddr, 'Sample row 15'),
('10.0.1.6'::inet, '02:00:00:00:00:10'::macaddr, 'Sample row 16'),
('10.0.1.7'::inet, '02:00:00:00:00:11'::macaddr, 'Sample row 17'),
('10.0.1.8'::inet, '02:00:00:00:00:12'::macaddr, 'Sample row 18'),
('10.0.1.9'::inet, '02:00:00:00:00:13'::macaddr, 'Sample row 19'),
('10.0.1.10'::inet, '02:00:00:00:00:14'::macaddr, 'Sample row 20'),
('172.16.0.1'::inet, '02:00:00:00:00:15'::macaddr, 'Sample row 21'),
('172.16.0.2'::inet, '02:00:00:00:00:16'::macaddr, 'Sample row 22'),
('172.16.0.3'::inet, '02:00:00:00:00:17'::macaddr, 'Sample row 23'),
('172.16.0.4'::inet, '02:00:00:00:00:18'::macaddr, 'Sample row 24'),
('172.16.0.5'::inet, '02:00:00:00:00:19'::macaddr, 'Sample row 25'),
('172.16.0.6'::inet, '02:00:00:00:00:1a'::macaddr, 'Sample row 26'),
('172.16.0.7'::inet, '02:00:00:00:00:1b'::macaddr, 'Sample row 27'),
('172.16.0.8'::inet, '02:00:00:00:00:1c'::macaddr, 'Sample row 28'),
('172.16.0.9'::inet, '02:00:00:00:00:1d'::macaddr, 'Sample row 29'),
('172.16.0.10'::inet, '02:00:00:00:00:1e'::macaddr, 'Sample row 30'),
('192.168.10.1'::inet, '02:00:00:00:00:1f'::macaddr, 'Sample row 31'),
('192.168.10.2'::inet, '02:00:00:00:00:20'::macaddr, 'Sample row 32'),
('192.168.10.3'::inet, '02:00:00:00:00:21'::macaddr, 'Sample row 33'),
('192.168.10.4'::inet, '02:00:00:00:00:22'::macaddr, 'Sample row 34'),
('192.168.10.5'::inet, '02:00:00:00:00:23'::macaddr, 'Sample row 35'),
('192.168.10.6'::inet, '02:00:00:00:00:24'::macaddr, 'Sample row 36'),
('192.168.10.7'::inet, '02:00:00:00:00:25'::macaddr, 'Sample row 37'),
('192.168.10.8'::inet, '02:00:00:00:00:26'::macaddr, 'Sample row 38'),
('192.168.10.9'::inet, '02:00:00:00:00:27'::macaddr, 'Sample row 39'),
('203.0.113.1'::inet, '02:00:00:00:00:28'::macaddr, 'Sample row 40');


-- Table: infoip.historial_mac
-- Columns: id, mac, ip, evento_ts
CREATE TABLE IF NOT EXISTS infoip.historial_mac (
    id SERIAL PRIMARY KEY,
    mac macaddr,
    ip inet,
    evento_ts TIMESTAMP WITH TIME ZONE DEFAULT now()
);

-- Insert 40 rows into historial_mac
INSERT INTO infoip.historial_mac (mac, ip, evento_ts) VALUES
('02:10:00:00:00:01'::macaddr, '10.0.0.1'::inet, now() - interval '40 days'),
('02:10:00:00:00:02'::macaddr, '10.0.0.2'::inet, now() - interval '39 days'),
('02:10:00:00:00:03'::macaddr, '10.0.0.3'::inet, now() - interval '38 days'),
('02:10:00:00:00:04'::macaddr, '10.0.0.4'::inet, now() - interval '37 days'),
('02:10:00:00:00:05'::macaddr, '10.0.0.5'::inet, now() - interval '36 days'),
('02:10:00:00:00:06'::macaddr, '10.0.0.6'::inet, now() - interval '35 days'),
('02:10:00:00:00:07'::macaddr, '10.0.0.7'::inet, now() - interval '34 days'),
('02:10:00:00:00:08'::macaddr, '10.0.0.8'::inet, now() - interval '33 days'),
('02:10:00:00:00:09'::macaddr, '10.0.0.9'::inet, now() - interval '32 days'),
('02:10:00:00:00:0a'::macaddr, '10.0.0.10'::inet, now() - interval '31 days'),
('02:10:00:00:00:0b'::macaddr, '10.0.1.1'::inet, now() - interval '30 days'),
('02:10:00:00:00:0c'::macaddr, '10.0.1.2'::inet, now() - interval '29 days'),
('02:10:00:00:00:0d'::macaddr, '10.0.1.3'::inet, now() - interval '28 days'),
('02:10:00:00:00:0e'::macaddr, '10.0.1.4'::inet, now() - interval '27 days'),
('02:10:00:00:00:0f'::macaddr, '10.0.1.5'::inet, now() - interval '26 days'),
('02:10:00:00:00:10'::macaddr, '172.16.0.1'::inet, now() - interval '25 days'),
('02:10:00:00:00:11'::macaddr, '172.16.0.2'::inet, now() - interval '24 days'),
('02:10:00:00:00:12'::macaddr, '172.16.0.3'::inet, now() - interval '23 days'),
('02:10:00:00:00:13'::macaddr, '172.16.0.4'::inet, now() - interval '22 days'),
('02:10:00:00:00:14'::macaddr, '172.16.0.5'::inet, now() - interval '21 days'),
('02:10:00:00:00:15'::macaddr, '172.16.0.6'::inet, now() - interval '20 days'),
('02:10:00:00:00:16'::macaddr, '172.16.0.7'::inet, now() - interval '19 days'),
('02:10:00:00:00:17'::macaddr, '172.16.0.8'::inet, now() - interval '18 days'),
('02:10:00:00:00:18'::macaddr, '172.16.0.9'::inet, now() - interval '17 days'),
('02:10:00:00:00:19'::macaddr, '172.16.0.10'::inet, now() - interval '16 days'),
('02:10:00:00:00:1a'::macaddr, '192.168.10.1'::inet, now() - interval '15 days'),
('02:10:00:00:00:1b'::macaddr, '192.168.10.2'::inet, now() - interval '14 days'),
('02:10:00:00:00:1c'::macaddr, '192.168.10.3'::inet, now() - interval '13 days'),
('02:10:00:00:00:1d'::macaddr, '192.168.10.4'::inet, now() - interval '12 days'),
('02:10:00:00:00:1e'::macaddr, '192.168.10.5'::inet, now() - interval '11 days'),
('02:10:00:00:00:1f'::macaddr, '192.168.10.6'::inet, now() - interval '10 days'),
('02:10:00:00:00:20'::macaddr, '192.168.10.7'::inet, now() - interval '9 days'),
('02:10:00:00:00:21'::macaddr, '192.168.10.8'::inet, now() - interval '8 days'),
('02:10:00:00:00:22'::macaddr, '192.168.10.9'::inet, now() - interval '7 days'),
('02:10:00:00:00:23'::macaddr, '203.0.113.1'::inet, now() - interval '6 days');

-- End of updated minimal script
