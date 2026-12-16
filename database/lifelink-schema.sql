-- LifeLink schema (MySQL 8). Optional: the app creates these tables itself when DDL_AUTO=update (default).
-- Use this file when you run with DDL_AUTO=none or validate.
CREATE DATABASE IF NOT EXISTS lifelink CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lifelink;

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(160) NOT NULL UNIQUE,
  phone VARCHAR(20),
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('MEMBER','ADMIN') NOT NULL DEFAULT 'MEMBER',
  enabled BIT NOT NULL DEFAULT 1,
  created_at DATETIME(6)
);

CREATE TABLE donor_profiles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  age INT,
  gender VARCHAR(30),
  blood_group VARCHAR(5) NOT NULL,
  city VARCHAR(100) NOT NULL,
  availability ENUM('AVAILABLE','UNAVAILABLE','TEMPORARILY_UNAVAILABLE') NOT NULL DEFAULT 'AVAILABLE',
  donated_before BIT,
  last_donation_date DATE,
  consent_to_contact BIT NOT NULL DEFAULT 0,
  profile_status ENUM('PENDING','ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_donor_search (blood_group, city, availability)
);

CREATE TABLE blood_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  reference VARCHAR(30) UNIQUE,
  requester_id BIGINT NOT NULL,
  blood_group VARCHAR(5) NOT NULL,
  units_required INT NOT NULL,
  urgency VARCHAR(30) NOT NULL,
  hospital_name VARCHAR(160) NOT NULL,
  hospital_city VARCHAR(100) NOT NULL,
  contact_number VARCHAR(20) NOT NULL,
  additional_information VARCHAR(1000),
  status ENUM('PENDING','APPROVED','REJECTED','FULFILLED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  admin_remark VARCHAR(500),
  reviewed_by BIGINT,
  reviewed_at DATETIME(6),
  created_at DATETIME(6),
  updated_at DATETIME(6),
  FOREIGN KEY (requester_id) REFERENCES users(id),
  FOREIGN KEY (reviewed_by) REFERENCES users(id),
  INDEX idx_req_owner (requester_id, status, created_at)
);

CREATE TABLE notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  recipient_id BIGINT NOT NULL,
  request_id BIGINT,
  message VARCHAR(500) NOT NULL,
  is_read BIT NOT NULL DEFAULT 0,
  created_at DATETIME(6),
  FOREIGN KEY (recipient_id) REFERENCES users(id),
  FOREIGN KEY (request_id) REFERENCES blood_requests(id),
  INDEX idx_note_user (recipient_id, is_read)
);

CREATE TABLE request_status_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL,
  changed_by BIGINT NOT NULL,
  old_status ENUM('PENDING','APPROVED','REJECTED','FULFILLED','CANCELLED'),
  new_status ENUM('PENDING','APPROVED','REJECTED','FULFILLED','CANCELLED') NOT NULL,
  remarks VARCHAR(500),
  created_at DATETIME(6),
  FOREIGN KEY (request_id) REFERENCES blood_requests(id),
  FOREIGN KEY (changed_by) REFERENCES users(id)
);
-- The administrator is created by the app at startup from ADMIN_EMAIL / ADMIN_PASSWORD (never store passwords in SQL files).
