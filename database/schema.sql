-- masih skema awal, blm fix

CREATE DATABASE IF NOT EXISTS sigma_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sigma_db;

CREATE TABLE users (
    user_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(190) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'MAHASISWA') NOT NULL,
    nim_nip VARCHAR(30) UNIQUE,
    phone VARCHAR(25),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE buildings (
    building_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    building_code VARCHAR(30) NOT NULL UNIQUE,
    building_name VARCHAR(120) NOT NULL,
    description TEXT,
    location VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE facilities (
    facility_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    facility_name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT
) ENGINE=InnoDB;

CREATE TABLE building_facilities (
    building_id BIGINT UNSIGNED NOT NULL,
    facility_id BIGINT UNSIGNED NOT NULL,
    quantity INT UNSIGNED NOT NULL DEFAULT 1,

    PRIMARY KEY (building_id, facility_id),

    CONSTRAINT fk_bf_building
        FOREIGN KEY (building_id)
        REFERENCES buildings(building_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_bf_facility
        FOREIGN KEY (facility_id)
        REFERENCES facilities(facility_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE reservations (
    reservation_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    building_id BIGINT UNSIGNED NOT NULL,
    verified_by BIGINT UNSIGNED NULL,

    purpose TEXT NOT NULL,
    participant_count INT UNSIGNED NOT NULL,

    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,

    status ENUM(
        'PENDING',
        'APPROVED',
        'REJECTED',
        'CANCELLED',
        'COMPLETED'
    ) NOT NULL DEFAULT 'PENDING',

    cancellation_reason TEXT,
    rejection_reason TEXT,

    verified_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_res_user
        FOREIGN KEY (user_id)
        REFERENCES users(user_id),

    CONSTRAINT fk_res_building
        FOREIGN KEY (building_id)
        REFERENCES buildings(building_id),

    CONSTRAINT fk_res_admin
        FOREIGN KEY (verified_by)
        REFERENCES users(user_id),

    CONSTRAINT chk_reservation_time
        CHECK (start_time < end_time),

    CONSTRAINT chk_participant_count
        CHECK (participant_count > 0),

    INDEX idx_res_building_time
        (building_id, start_time, end_time),

    INDEX idx_res_status (status)
) ENGINE=InnoDB;

CREATE TABLE reservation_status_history (
    history_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT UNSIGNED NOT NULL,
    changed_by BIGINT UNSIGNED NOT NULL,

    old_status ENUM(
        'PENDING',
        'APPROVED',
        'REJECTED',
        'CANCELLED',
        'COMPLETED'
    ) NULL,

    new_status ENUM(
        'PENDING',
        'APPROVED',
        'REJECTED',
        'CANCELLED',
        'COMPLETED'
    ) NOT NULL,

    notes TEXT,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_history_reservation
        FOREIGN KEY (reservation_id)
        REFERENCES reservations(reservation_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_history_user
        FOREIGN KEY (changed_by)
        REFERENCES users(user_id),

    INDEX idx_history_reservation (reservation_id)
) ENGINE=InnoDB;