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
