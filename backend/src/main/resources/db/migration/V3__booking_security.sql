-- Projet : KHADAMAT
-- Fichier : V3__booking_security.sql
-- Description : Compteur d'essais du code PIN d'intervention
-- Responsable(s) :
-- - EL OUALI Ahmed

ALTER TABLE bookings ADD COLUMN pin_attempts TINYINT UNSIGNED NOT NULL DEFAULT 0;
