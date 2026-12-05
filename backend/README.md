# Khadamat — Backend (Spring Boot + MySQL)

Étapes 1 à 3 : socle, **authentification**, **profils, services, recherche, créneaux**,
**réservations (statuts, PIN), avis, notifications, vérification des professionnels**.

## Contenu

| Élément | Détail |
|---|---|
| Base de données | `V1` crée les 16 tables, `V2` les catégories, `V3` le compteur d'essais du PIN, `V4` les photos de verification (Flyway, automatique au démarrage) |
| Authentification | inscription, connexion, refresh token tourné, déconnexion, mot de passe oublié/réinitialisé, verrouillage après 5 échecs |
| Professionnels | profil, services (créer, modifier, activer), disponibilités hebdomadaires |
| Recherche client | mot-clé, catégorie, ville, prix max, note min, tri, pagination, fiche détaillée |
| Créneaux | toutes les 30 min selon la durée du service, préavis 1 h, moins les interventions déjà acceptées |
| Réservations | demande, acceptation avec prix ferme, refus, annulation, démarrage par code PIN, fin ; expiration automatique après 24 h |
| Règles | machine à états : 8 transitions autorisées sur 108 combinaisons ; verrou anti-double-réservation ; 404 (et non 403) sur la réservation d'autrui |
| Avis | note 1 à 5 après une intervention terminée, une seule fois, moyenne recalculée |
| Notifications | dans l'application (liste, compteur, marquage lu) ; les push FCM viendront plus tard |
| Vérification | le professionnel envoie sa CIN, le nom de la carte, une photo de la carte et un selfie (chiffrés AES-GCM, supprimés après la décision) ; l'administrateur compare dans l'application de bureau puis approuve ou refuse |
| SmartMatch | score sur 100 (distance 30, disponibilité 20, note 25, prix 15, expérience 10) avec le détail renvoyé dans `breakdown` ; tri aussi par note, prix, distance ; filtre par rayon |
| Prix juste | compare le prix du professionnel à la médiane de sa catégorie : `GOOD`, `FAIR` ou `HIGH` |
| Assistant | texte libre (français, anglais, arabe, darija ; tolère une faute de frappe) → catégorie, urgence, date (« demain », « urgent »…) ; ne réserve jamais à la place du client |
| Messagerie | un fil par réservation, relevé toutes les 5 s avec `afterId` ; fermé si la réservation est annulée ou refusée |
| Signalements | le client ou le professionnel signale l'autre participant ; l'administrateur les consulte et les clôture |
| Tests | tests unitaires (état, scoring, géo, assistant, messages, signalements…) + tests d'intégration (MySQL requis) |

## Prérequis
JDK 17 ou 21, Maven 3.9+, **MySQL 8** (MariaDB/XAMPP non testé).

## Lancer
1. MySQL démarré. Le profil `dev` crée la base `khadamat` (utilisateur `root`, mot de passe vide par défaut ; sinon `set DB_PASSWORD=...`).
2. `mvn spring-boot:run -Dspring-boot.run.profiles=dev`
3. Flyway applique V1 à V4. Swagger : `http://localhost:8080/swagger-ui.html`

Le démarrage peut être relancé sans créer de doublons : il crée aussi 5 professionnels vérifiés de démonstration.

### Comptes de démonstration (profil dev uniquement)
| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@khadamat.ma | Admin#2026 |
| Client | client@khadamat.ma | Client#2026 |
| Professionnels vérifiés | pro@, rachid@, khadija@, mohamed@, said@khadamat.ma | Pro#2026x |

### Variables d'environnement (production)
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (32 caractères minimum) et `CIN_ENCRYPTION_KEY`
(16 caractères minimum). **Sauvegardez `CIN_ENCRYPTION_KEY`** : sans elle les CIN enregistrées deviennent illisibles.
Le profil `dev` fournit des valeurs par défaut qui ne doivent jamais servir en production.

## Tester
```bash
mvn test                  # tests unitaires (sans base de données)
mvn test -Pintegration    # + tests d'intégration (base khadamat_test, créée automatiquement)
```
Postman : importer les 4 collections de `docs/postman/` (Auth, Catalogue, Réservations, SmartFeatures) et `Khadamat-local.postman_environment.json`.
Les requêtes *Login* enregistrent automatiquement les jetons.

## Endpoints

| Méthode | URL | Accès | Codes |
|---|---|---|---|
| POST | `/api/auth/register`, `/login`, `/refresh`, `/logout`, `/forgot-password`, `/reset-password` | Public | 200, 201, 204, 400, 401, 409, 429 |
| GET / PUT | `/api/users/me` | Connecté | 200, 400, 401, 409 |
| PUT | `/api/users/me/password` | Connecté | 204, 400 |
| GET | `/api/categories` | Public | 200 |
| GET | `/api/professionals` (recherche : `q`, `categoryId`, `city`, `minRating`, `maxPrice`, `sort`=smartmatch\|rating\|experience\|price\|distance, `lat`, `lng`, `radiusKm`, `date`, `time`, `page`, `size`) | Connecté | 200 |
| POST | `/api/assistant/analyze` | Client | 200, 400 |
| GET / POST | `/api/bookings/{id}/messages` (`afterId` pour le relevé) | Client ou professionnel de la réservation | 200, 201, 400, 404, 409 |
| POST | `/api/reports` | Participant de la réservation | 201, 400, 404 |
| GET / PATCH | `/api/admin/reports` · `/{id}` | Administrateur | 200, 403, 404 |
| GET | `/api/professionals/{id}` · `/{id}/slots` · `/{id}/reviews` | Connecté | 200, 400, 404 |
| GET / PUT | `/api/professionals/me` · `/me/availability` | Professionnel | 200, 400 |
| POST | `/api/professionals/me/verification` (multipart : `cin`, `cardName`, `cardImage`, `selfie`) | Professionnel | 202, 400, 409, 413 |
| GET / POST / PUT / PATCH | `/api/services/mine` · `/api/services` · `/{id}` · `/{id}/active` | Professionnel | 200, 201, 400, 404 |
| POST | `/api/bookings` | Client | 201, 400, 409 |
| GET | `/api/bookings/my` · `/incoming` · `/{id}` | Client · Professionnel · les deux | 200, 404 |
| PATCH | `/api/bookings/{id}/accept` · `/reject` · `/start` · `/complete` | Professionnel concerné | 200, 400, 404, 409, 429 |
| PATCH | `/api/bookings/{id}/cancel` | Client ou professionnel concerné | 200, 400, 404, 409 |
| POST | `/api/reviews` | Client de la réservation | 201, 400, 404, 409 |
| GET | `/api/notifications` · `/unread-count` | Connecté | 200 |
| PATCH | `/api/notifications/{id}/read` · `/read-all` | Connecté | 204, 404 |
| GET | `/api/admin/verifications` | Administrateur | 200, 403 |
| PATCH | `/api/admin/verifications/{id}/approve` · `/reject` | Administrateur | 204, 400, 409 |

Codes d'erreur métier principaux : `SLOT_UNAVAILABLE`, `BOOKING_ALREADY_EXISTS`, `BOOKING_NOT_FOUND`,
`INVALID_STATUS_TRANSITION`, `REASON_REQUIRED`, `INVALID_PIN`, `PIN_LOCKED`, `NOT_TODAY`, `BOOKING_IN_THE_PAST`,
`BOOKING_NOT_COMPLETED`, `CHAT_CLOSED`, `INVALID_MESSAGE`, `REVIEW_ALREADY_EXISTS`, `INVALID_CIN`, `INVALID_CARD_NAME`, `INVALID_IMAGE`, `VERIFICATION_NOT_ALLOWED`, `CONCURRENT_UPDATE`,
`INVALID_CREDENTIALS`, `ACCOUNT_LOCKED`, `EMAIL_ALREADY_USED`, `WEAK_PASSWORD`, `VALIDATION_ERROR`.

## Règles de confidentialité
- Le professionnel ne voit que le quartier et la ville tant qu'il n'a pas accepté ; la rue et le téléphone du client apparaissent ensuite.
- Le code PIN n'est jamais renvoyé au professionnel : seul le client le voit, tant que la demande est « acceptée ».
- La CIN est chiffrée en base ; seul l'administrateur la voit, déchiffrée, dans la file de vérification.

## Structure
```text
src/main/java/com/khadamat/api
├─ common/ config/ security/        erreurs, sécurité, JWT, chiffrement de la CIN
└─ modules/
   ├─ auth/  user/                  comptes, session, adresses
   ├─ professional/  catalog/       profils, vérification, services, catégories
   ├─ availability/                 disponibilités, créneaux libres
   ├─ booking/                      réservations, machine à états, expiration
   ├─ matching/  assistant/         SmartMatch, prix juste, distance, assistant
   ├─ message/  report/             messagerie, signalements
   ├─ review/  notification/        avis, notifications
   └─ admin/                        vérification des professionnels
src/main/resources/db/migration     V1 schéma, V2 catégories, V3 PIN, V4 photos de verification
```
