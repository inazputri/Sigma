-- seed data awal untuk pengujian, bisa dihapus nanti

USE sigma_db;

INSERT INTO buildings
(building_code, building_name, description, location)
VALUES
('GDG-001', 'Gedung Dome', 'Gedung kegiatan universitas', 'Universitas Mataram'),
('GDG-002', 'Gedung Auditorium', 'Gedung serbaguna', 'Universitas Mataram');

INSERT INTO facilities (facility_name, description)
VALUES
('Proyektor', 'Perangkat presentasi'),
('Sound System', 'Perangkat audio'),
('AC', 'Pendingin ruangan'),
('Kursi', 'Fasilitas tempat duduk');

INSERT INTO building_facilities
(building_id, facility_id, quantity)
VALUES
(1, 1, 2),
(1, 2, 1),
(1, 3, 4),
(2, 2, 1),
(2, 4, 100);