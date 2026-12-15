-- masih skema awal, blm fix

CREATE DATABASE IF NOT EXISTS sigma_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE sigma_db;

CREATE TABLE IF NOT EXISTS users (
    user_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(120) NOT NULL,
    email         VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('ADMIN', 'MAHASISWA') NOT NULL,
    nim_nip       VARCHAR(30) NOT NULL,
    phone         VARCHAR(25) NULL,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_email (email),
    UNIQUE KEY uq_users_nim_nip (nim_nip),
    KEY idx_users_role_active (role, is_active)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS buildings (
    building_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    building_code VARCHAR(30) NOT NULL,
    building_name VARCHAR(120) NOT NULL,
    description   TEXT NULL,
    location      VARCHAR(255) NULL,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (building_id),
    UNIQUE KEY uq_buildings_code (building_code),
    KEY idx_buildings_active (is_active)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rooms (
    room_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    building_id   BIGINT UNSIGNED NOT NULL,
    room_code     VARCHAR(30) NOT NULL,
    room_name     VARCHAR(120) NOT NULL,
    capacity      INT UNSIGNED NOT NULL,
    description   TEXT NULL,
    room_status   ENUM('ACTIVE', 'MAINTENANCE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (room_id),
    UNIQUE KEY uq_rooms_code (room_code),
    KEY idx_rooms_building (building_id),
    KEY idx_rooms_status_capacity (room_status, capacity),
    CONSTRAINT fk_rooms_building
      FOREIGN KEY (building_id) REFERENCES buildings (building_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_rooms_capacity CHECK (capacity > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS facilities (
    facility_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    facility_name VARCHAR(100) NOT NULL,
    description   TEXT NULL,
    PRIMARY KEY (facility_id),
    UNIQUE KEY uq_facilities_name (facility_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS room_facilities (
    room_id     BIGINT UNSIGNED NOT NULL,
    facility_id BIGINT UNSIGNED NOT NULL,
    quantity    INT UNSIGNED NOT NULL DEFAULT 1,
    PRIMARY KEY (room_id, facility_id),
    KEY idx_room_facilities_facility (facility_id),
    CONSTRAINT fk_room_facilities_room
      FOREIGN KEY (room_id) REFERENCES rooms (room_id)
      ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_room_facilities_facility
      FOREIGN KEY (facility_id) REFERENCES facilities (facility_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_room_facilities_quantity CHECK (quantity > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservations (
    reservation_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id           BIGINT UNSIGNED NOT NULL,
    room_id           BIGINT UNSIGNED NOT NULL,
    verified_by       BIGINT UNSIGNED NULL,
    purpose           VARCHAR(500) NOT NULL,
    participant_count INT UNSIGNED NOT NULL,
    start_time        DATETIME NOT NULL,
    end_time          DATETIME NOT NULL,
    status            ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED')
                      NOT NULL DEFAULT 'PENDING',
    cancellation_reason VARCHAR(500) NULL,
    verified_at       DATETIME NULL,
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (reservation_id),
    KEY idx_reservations_user (user_id),
    KEY idx_reservations_room_time_status (room_id, status, start_time, end_time),
    KEY idx_reservations_verified_by (verified_by),
    CONSTRAINT fk_reservations_user
      FOREIGN KEY (user_id) REFERENCES users (user_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_reservations_room
      FOREIGN KEY (room_id) REFERENCES rooms (room_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_reservations_verifier
      FOREIGN KEY (verified_by) REFERENCES users (user_id)
      ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT chk_reservations_participants CHECK (participant_count > 0),
    CONSTRAINT chk_reservations_time CHECK (start_time < end_time)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservation_status_history (
    history_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT UNSIGNED NOT NULL,
    changed_by     BIGINT UNSIGNED NOT NULL,
    old_status     ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED') NULL,
    new_status     ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED') NOT NULL,
    notes          VARCHAR(500) NULL,
    changed_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (history_id),
    KEY idx_reservation_history_reservation_time (reservation_id, changed_at),
    KEY idx_reservation_history_changed_by (changed_by),
    CONSTRAINT fk_reservation_history_reservation
      FOREIGN KEY (reservation_id) REFERENCES reservations (reservation_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_reservation_history_user
      FOREIGN KEY (changed_by) REFERENCES users (user_id)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;