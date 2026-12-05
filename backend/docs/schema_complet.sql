-- Projet : KHADAMAT
-- Fichier : schema_complet.sql
-- Description : Schema complet (V1 + V2 + V3) a executer a la main si Flyway ne fonctionne pas sur l'hebergeur (puis FLYWAY_ENABLED=false)
-- Responsable(s) :
-- - BOUSSAK Abdellah
-- ===== V1__schema.sql =====
-- Projet : KHADAMAT
-- Fichier : V1__schema.sql
-- Description : Creation du schema MySQL 8 complet (16 tables)
-- Responsable(s) :
-- - EL OUALI Ahmed
-- - BOUSSAK Abdellah
-- - BOUSSAK Abderrahman

CREATE TABLE users (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  role ENUM('CLIENT','PROFESSIONAL','ADMIN') NOT NULL,
  first_name VARCHAR(60) NOT NULL,
  last_name VARCHAR(60) NOT NULL,
  email VARCHAR(150) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  status ENUM('ACTIVE','SUSPENDED','DELETED') NOT NULL DEFAULT 'ACTIVE',
  preferred_language CHAR(2) NOT NULL DEFAULT 'fr',
  failed_login_attempts TINYINT UNSIGNED NOT NULL DEFAULT 0,
  locked_until DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_users_email (email),
  UNIQUE KEY uq_users_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE professionals (
  user_id BIGINT UNSIGNED PRIMARY KEY,
  business_name VARCHAR(100) NOT NULL,
  bio TEXT NULL,
  experience_years TINYINT UNSIGNED NOT NULL DEFAULT 0,
  cin_encrypted VARCHAR(255) NULL,
  photo_path VARCHAR(255) NULL,
  city VARCHAR(80) NOT NULL,
  district VARCHAR(80) NULL,
  latitude DECIMAL(9,6) NULL,
  longitude DECIMAL(9,6) NULL,
  service_radius_km SMALLINT UNSIGNED NOT NULL DEFAULT 15,
  verification_status ENUM('NOT_SUBMITTED','PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'NOT_SUBMITTED',
  verification_note VARCHAR(255) NULL,
  verified_at DATETIME NULL,
  rating_avg DECIMAL(3,2) NOT NULL DEFAULT 0.00,
  rating_count INT UNSIGNED NOT NULL DEFAULT 0,
  completed_count INT UNSIGNED NOT NULL DEFAULT 0,
  CONSTRAINT fk_pro_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT ck_pro_lat CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
  CONSTRAINT ck_pro_lng CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
  CONSTRAINT ck_pro_rating CHECK (rating_avg BETWEEN 0 AND 5),
  KEY idx_pro_city (city, verification_status),
  KEY idx_pro_geo (latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certificates (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  professional_id BIGINT UNSIGNED NOT NULL,
  domain VARCHAR(100) NOT NULL,
  institute VARCHAR(120) NOT NULL,
  obtained_on DATE NULL,
  file_path VARCHAR(255) NULL,
  CONSTRAINT fk_cert_pro FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE CASCADE,
  KEY idx_cert_pro (professional_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE categories (
  id SMALLINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name_fr VARCHAR(60) NOT NULL,
  name_ar VARCHAR(60) NULL,
  description VARCHAR(255) NULL,
  icon VARCHAR(40) NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_cat_name (name_fr)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE services (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  professional_id BIGINT UNSIGNED NOT NULL,
  category_id SMALLINT UNSIGNED NOT NULL,
  title VARCHAR(120) NOT NULL,
  description TEXT NULL,
  price_min DECIMAL(10,2) NOT NULL,
  price_max DECIMAL(10,2) NULL,
  duration_minutes SMALLINT UNSIGNED NOT NULL DEFAULT 60,
  photo_path VARCHAR(255) NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_srv_pro FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE CASCADE,
  CONSTRAINT fk_srv_cat FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT,
  CONSTRAINT ck_srv_price CHECK (price_min >= 0 AND (price_max IS NULL OR price_max >= price_min)),
  CONSTRAINT ck_srv_duration CHECK (duration_minutes BETWEEN 15 AND 720),
  KEY idx_srv_cat_active (category_id, is_active),
  KEY idx_srv_pro (professional_id),
  FULLTEXT KEY ft_srv_text (title, description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE addresses (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  label VARCHAR(40) NOT NULL DEFAULT 'Domicile',
  line1 VARCHAR(200) NOT NULL,
  district VARCHAR(80) NULL,
  city VARCHAR(80) NOT NULL,
  country VARCHAR(60) NOT NULL DEFAULT 'Maroc',
  latitude DECIMAL(9,6) NULL,
  longitude DECIMAL(9,6) NULL,
  is_default BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_addr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  KEY idx_addr_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE availability (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  professional_id BIGINT UNSIGNED NOT NULL,
  day_of_week TINYINT UNSIGNED NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  CONSTRAINT fk_av_pro FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE CASCADE,
  CONSTRAINT ck_av_day CHECK (day_of_week BETWEEN 1 AND 7),
  CONSTRAINT ck_av_time CHECK (end_time > start_time),
  KEY idx_av_pro_day (professional_id, day_of_week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE bookings (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  client_id BIGINT UNSIGNED NOT NULL,
  professional_id BIGINT UNSIGNED NOT NULL,
  service_id BIGINT UNSIGNED NOT NULL,
  address_id BIGINT UNSIGNED NOT NULL,
  scheduled_start DATETIME NOT NULL,
  duration_minutes SMALLINT UNSIGNED NOT NULL,
  scheduled_end DATETIME NOT NULL,
  description TEXT NULL,
  problem_photo_path VARCHAR(255) NULL,
  estimated_price DECIMAL(10,2) NOT NULL,
  final_price DECIMAL(10,2) NULL,
  status ENUM('PENDING','ACCEPTED','REJECTED','CANCELLED','IN_PROGRESS','COMPLETED') NOT NULL DEFAULT 'PENDING',
  cancel_reason VARCHAR(255) NULL,
  cancelled_by ENUM('CLIENT','PROFESSIONAL','SYSTEM') NULL,
  start_pin CHAR(4) NULL,
  version INT UNSIGNED NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_bk_client FOREIGN KEY (client_id) REFERENCES users(id) ON DELETE RESTRICT,
  CONSTRAINT fk_bk_pro FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE RESTRICT,
  CONSTRAINT fk_bk_service FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE RESTRICT,
  CONSTRAINT fk_bk_address FOREIGN KEY (address_id) REFERENCES addresses(id) ON DELETE RESTRICT,
  CONSTRAINT ck_bk_time CHECK (scheduled_end > scheduled_start),
  CONSTRAINT ck_bk_price CHECK (estimated_price >= 0 AND (final_price IS NULL OR final_price > 0)),
  KEY idx_bk_pro_time (professional_id, scheduled_start, status),
  KEY idx_bk_client_status (client_id, status, scheduled_start),
  KEY idx_bk_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE booking_status_history (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT UNSIGNED NOT NULL,
  from_status VARCHAR(20) NULL,
  to_status VARCHAR(20) NOT NULL,
  changed_by BIGINT UNSIGNED NULL,
  note VARCHAR(255) NULL,
  changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_hist_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
  KEY idx_hist_booking (booking_id, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reviews (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT UNSIGNED NOT NULL,
  client_id BIGINT UNSIGNED NOT NULL,
  professional_id BIGINT UNSIGNED NOT NULL,
  rating TINYINT UNSIGNED NOT NULL,
  comment VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_review_booking (booking_id),
  CONSTRAINT fk_rev_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
  CONSTRAINT fk_rev_client FOREIGN KEY (client_id) REFERENCES users(id) ON DELETE RESTRICT,
  CONSTRAINT fk_rev_pro FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE CASCADE,
  CONSTRAINT ck_rev_rating CHECK (rating BETWEEN 1 AND 5),
  KEY idx_rev_pro (professional_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE messages (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT UNSIGNED NOT NULL,
  sender_id BIGINT UNSIGNED NOT NULL,
  body VARCHAR(1000) NOT NULL,
  sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at DATETIME NULL,
  CONSTRAINT fk_msg_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
  CONSTRAINT fk_msg_sender FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE RESTRICT,
  KEY idx_msg_booking (booking_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  type VARCHAR(40) NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(255) NOT NULL,
  booking_id BIGINT UNSIGNED NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_notif_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
  KEY idx_notif_user (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE device_tokens (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  fcm_token VARCHAR(255) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_device_token (fcm_token),
  CONSTRAINT fk_dev_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at DATETIME NOT NULL,
  revoked BOOLEAN NOT NULL DEFAULT FALSE,
  UNIQUE KEY uq_refresh_hash (token_hash),
  CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE password_reset_tokens (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at DATETIME NOT NULL,
  used_at DATETIME NULL,
  UNIQUE KEY uq_reset_hash (token_hash),
  CONSTRAINT fk_pr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reports (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  reporter_id BIGINT UNSIGNED NOT NULL,
  booking_id BIGINT UNSIGNED NULL,
  reported_user_id BIGINT UNSIGNED NULL,
  kind ENUM('COMPLAINT','REPORT') NOT NULL,
  reason VARCHAR(80) NOT NULL,
  details VARCHAR(1000) NULL,
  status ENUM('OPEN','IN_REVIEW','CLOSED') NOT NULL DEFAULT 'OPEN',
  admin_note VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  closed_at DATETIME NULL,
  CONSTRAINT fk_rep_reporter FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_rep_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
  CONSTRAINT fk_rep_reported FOREIGN KEY (reported_user_id) REFERENCES users(id) ON DELETE SET NULL,
  KEY idx_rep_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== V2__seed_categories.sql =====
-- Projet : KHADAMAT
-- Fichier : V2__seed_categories.sql
-- Description : Categories initiales de services
-- Responsable(s) :
-- - EL OUALI Ahmed

INSERT INTO categories (name_fr, name_ar, description, icon) VALUES
 ('Plomberie',   'سباكة',   'Fuites, robinets, canalisations, chauffe-eau', 'ic_plumbing'),
 ('Électricité', 'كهرباء', 'Pannes, prises, tableaux électriques, luminaires', 'ic_electric'),
 ('Ménage',      'تنظيف',   'Nettoyage régulier ou ponctuel', 'ic_cleaning'),
 ('Réparation',  'إصلاح',   'Électroménager, serrures, petits travaux', 'ic_repair');

-- ===== V3__booking_security.sql =====
-- Projet : KHADAMAT
-- Fichier : V3__booking_security.sql
-- Description : Compteur d'essais du code PIN d'intervention
-- Responsable(s) :
-- - EL OUALI Ahmed

ALTER TABLE bookings ADD COLUMN pin_attempts TINYINT UNSIGNED NOT NULL DEFAULT 0;
