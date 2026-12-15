-- seed data awal untuk pengujian

USE sigma_db;

INSERT INTO buildings (building_code, building_name, description, location, is_active)
VALUES
  ('GED-A', 'Gedung A', 'Data contoh untuk pengujian SIGMA', 'Universitas Mataram', TRUE)
ON DUPLICATE KEY UPDATE
  building_name = VALUES(building_name),
  description = VALUES(description),
  location = VALUES(location),
  is_active = VALUES(is_active);

INSERT INTO rooms (building_id, room_code, room_name, capacity, description, room_status)
SELECT b.building_id, sample.room_code, sample.room_name, sample.capacity,
       sample.description, 'ACTIVE'
FROM buildings b
JOIN (
  SELECT 'GED-A-101' AS room_code, 'Ruang 101' AS room_name, 30 AS capacity,
         'Ruang contoh untuk pengujian reservasi' AS description, 'GED-A' AS building_code
  UNION ALL
  SELECT 'GED-A-102', 'Ruang 102', 50,
         'Ruang contoh kedua untuk pengujian reservasi', 'GED-A'
) AS sample ON sample.building_code = b.building_code
ON DUPLICATE KEY UPDATE
  room_name = VALUES(room_name),
  capacity = VALUES(capacity),
  description = VALUES(description),
  room_status = VALUES(room_status);

INSERT INTO facilities (facility_name, description)
VALUES
  ('Proyektor', 'Perangkat proyeksi'),
  ('Papan Tulis', 'Papan tulis ruangan'),
  ('Pendingin Ruangan', 'AC atau pendingin ruangan'),
  ('Sound System', 'Perangkat audio')
ON DUPLICATE KEY UPDATE description = VALUES(description);

INSERT INTO room_facilities (room_id, facility_id, quantity)
SELECT r.room_id, f.facility_id, 1
FROM rooms r
JOIN facilities f ON f.facility_name IN ('Proyektor', 'Papan Tulis', 'Pendingin Ruangan')
WHERE r.room_code = 'GED-A-101'
ON DUPLICATE KEY UPDATE quantity = VALUES(quantity);

INSERT INTO room_facilities (room_id, facility_id, quantity)
SELECT r.room_id, f.facility_id, 1
FROM rooms r
JOIN facilities f ON f.facility_name IN ('Proyektor', 'Papan Tulis', 'Pendingin Ruangan', 'Sound System')
WHERE r.room_code = 'GED-A-102'
ON DUPLICATE KEY UPDATE quantity = VALUES(quantity);
