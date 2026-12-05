# Khadamat — Application Android + backend

Projet du groupe G8 : EL OUALI Ahmed, BOUSSAK Abdellah, BOUSSAK Abderrahman.
Plateforme de services à domicile : le client réserve un professionnel, le professionnel est vérifié (carte d'identité + selfie) par l'administrateur.

| Dossier | Contenu | S'ouvre avec |
|---|---|---|
| `android/` | Application mobile (Java, XML, Retrofit, MVVM) | Android Studio |
| `backend/` | API Spring Boot 3 + MySQL (Flyway, JWT) | IntelliJ IDEA (projet Maven) ou `mvn` |

L'application de bureau de l'administrateur est dans un dépôt séparé : `Khadamat-Admin`.

## Lancer le projet (sur un PC)
1. Installer **JDK 17 ou 21**, **Maven**, **MySQL 8** (démarré, utilisateur `root`).
2. Backend, dans `backend/` :
   `mvn spring-boot:run -Dspring-boot.run.profiles=dev`
   Si MySQL a un mot de passe : `set DB_PASSWORD=...` avant la commande.
   La base `khadamat` et les tables (Flyway V1 à V4) sont créées automatiquement.
3. Application : ouvrir `android/` dans Android Studio, attendre la synchronisation Gradle, lancer sur l'émulateur.

## Comptes de démonstration (profil dev uniquement)
| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@khadamat.ma | Admin#2026 |
| Client | client@khadamat.ma | Client#2026 |
| Professionnel | pro@khadamat.ma | Pro#2026x |

Le professionnel de démonstration est déjà vérifié : pour tester la vérification par photos, créer un nouveau compte professionnel.

## Tester sur un vrai téléphone
L'émulateur joint le PC avec `10.0.2.2`. Un vrai téléphone, sur le même Wi-Fi que le PC, a besoin de l'adresse IP du PC (commande `ipconfig`) :
dans `android/app/build.gradle`, bloc `debug`, remplacer `http://10.0.2.2:8080/` par `http://ADRESSE_IP_DU_PC:8080/`, puis *Build > Build APK(s)*.
Autoriser Java dans le pare-feu Windows (réseau privé) si le téléphone n'arrive pas à joindre le serveur.

Plus de détails : `backend/README.md` et `android/README.md`.
