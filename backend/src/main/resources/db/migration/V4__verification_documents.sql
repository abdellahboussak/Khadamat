-- Projet : KHADAMAT
-- Fichier : V4__verification_documents.sql
-- Description : Photos de la carte d'identite et selfie fournis pour la verification d'un professionnel
-- Responsable(s) :
-- - BOUSSAK Abdellah

-- Les images sont chiffrees (AES-GCM) par le backend avant d'etre enregistrees.
-- Elles sont supprimees des que l'administrateur a pris sa decision.
CREATE TABLE verification_documents (
  professional_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
  card_name VARCHAR(120) NOT NULL,
  card_image LONGBLOB NOT NULL,
  selfie_image LONGBLOB NOT NULL,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_vdoc_professional FOREIGN KEY (professional_id) REFERENCES professionals(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
