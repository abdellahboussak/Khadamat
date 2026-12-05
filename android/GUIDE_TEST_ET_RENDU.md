# Khadamat : guide de test et de rendu (phase 4)

## 1. Lancer
1. Backend : `mvn spring-boot:run -Dspring-boot.run.profiles=dev` (MySQL démarré). Flyway applique V1, V2, V3 tout seul.
2. Android Studio : ouvrir le dossier qui contient `settings.gradle`, **Sync Project with Gradle Files**, lancer sur l'émulateur.
3. L'application joint le serveur par `http://10.0.2.2:8080/`.

Comptes : client@khadamat.ma / Client#2026 · pro@khadamat.ma / Pro#2026x · admin@khadamat.ma / Admin#2026 (admin = tableau de bord à part).

## 2. Scénario de test (≈ 10 min)
| # | Action | Résultat attendu |
|---|---|---|
| 1 | Connexion client | Accueil : bandeau, assistant, puces de catégories et de tri, barre du bas |
| 2 | Écrire « mon robinet fuit, demain matin » puis **Analyser** | Catégorie Plomberie cochée, mention « demain », liste filtrée |
| 3 | Toucher **Autour de moi** → autoriser | Distances en km, tri SmartMatch avec la distance. Sur émulateur : ⋯ → Location → cliquer un point à Casablanca sur la carte, puis **Set Location** (sinon l'émulateur reste en Californie et les distances font ~9 600 km) |
| 4 | Refuser la permission | Message clair, la recherche continue sans distance |
| 5 | Toucher **Pourquoi ce professionnel ?** | Fenêtre avec les 5 critères et leurs points |
| 6 | Toucher une carte métier (Électricité…) | La liste se filtre ; chaque professionnel a l'illustration de son métier |
| 7 | Fiche → service → date → créneau → adresse → envoyer | Demande « En attente » |
| 8 | Connexion pro → Demandes → Accepter avec un prix ferme | Le client voit son code PIN |
| 9 | Détail réservation → **Messages** (client puis pro) | Les messages apparaissent chez l'autre en ≤ 5 s |
| 10 | **Signaler un problème** | Message « Signalement envoyé » ; visible côté API `/api/admin/reports` |
| 11 | Barre du bas → Profil → Langue → العربية | Interface en arabe, de droite à gauche |
| 12 | Pro → **Définir ma position** | Position enregistrée, utilisée pour calculer les distances des clients |

## 3. Tests automatiques
- Android : `./gradlew testDebugUnitTest` (formatage, messages d'erreur, initiales)
- Backend : `mvn test` (sans base) puis `mvn test -Pintegration` (MySQL)

## 4. APK à envoyer aux testeurs
1. Hébergez le backend (voir `HEBERGEMENT_GRATUIT.md`) et mettez son adresse dans `PRODUCTION_URL` (`app/build.gradle`).
2. Android Studio : **Build → Select Build Variant…** → choisir **release** pour le module `app`.
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)**, puis « locate ».
4. Fichier : `app/build/outputs/apk/release/app-release.apk`. Envoyez-le par WhatsApp ou Drive ; sur le téléphone : autoriser « sources inconnues » puis installer.
(Cet APK est signé avec la clé de debug de votre PC : parfait pour des tests, pas pour le Play Store.)

## 5. Ce qui n'est pas dans cette version (à dire honnêtement au jury)
- **Notifications push FCM** : demandent un projet Firebase et un fichier `google-services.json` à vous. Les notifications existent dans l'application (liste + compteur) ; le backend est prêt à recevoir un envoi FCM comme extension.
- **Carte** : retirée (les tuiles gratuites d'OpenStreetMap bloquent les applications inconnues). Les distances et le tri « plus proche » restent.
- **Photos** (profil, problème) : non implémentées ; la base prévoit déjà les champs `photoPath`.
- **Tableau de bord administrateur** : projet Java bureau séparé ; le backend fournit déjà les routes `/api/admin/*`.

## 6. Plan de présentation (10 min)
1. Problème et marché marocain (1 min) · 2. Démo client : assistant, SmartMatch, distances (3 min) · 3. Démo réservation : PIN, messagerie, avis (3 min) · 4. Sécurité et architecture : JWT, machine à états, verrous, 404 plutôt que 403 (2 min) · 5. Limites et suite : FCM, photos, paiement (1 min).

Différenciants à citer : score SmartMatch **explicable**, verdict « Prix juste », avis **prouvés par le code PIN**, assistant de diagnostic, messagerie liée à la réservation.
