# Héberger Khadamat gratuitement (backend + base de données)

Architecture : **APK Android → Render (backend Spring Boot, gratuit) → TiDB Cloud (base MySQL, gratuite)**.
Aucune carte bancaire n'est demandée par Render ni par TiDB Starter au départ (vérifié sur leurs pages officielles le 30/11/2026).

## À savoir avant de commencer (limites du gratuit)
- **Render gratuit s'endort après 15 min sans requête** et met environ **1 minute** à se réveiller. Le premier écran de l'application peut donc être lent : c'est normal, l'application attend jusqu'à 90 s.
- 750 h gratuites par mois : suffisant pour des tests.
- La base gratuite de Render est **PostgreSQL et expire après 30 jours** : on ne l'utilise pas. Aiven a aussi retiré son MySQL gratuit. C'est pourquoi on utilise **TiDB Cloud**, compatible MySQL.
- Les comptes de démonstration (`client@khadamat.ma`, `pro@khadamat.ma`…) seront créés sur le serveur public avec leurs mots de passe connus. Pour une démo universitaire c'est pratique ; pour de vrais utilisateurs, mettez `SEED_DEMO=false`.
- **Non testé par moi** : Flyway sur TiDB. Si le démarrage échoue à cause de Flyway, utilisez le plan B de l'étape 2.

## Étape 1 : mettre le backend sur GitHub
1. Créez un dépôt GitHub **privé** et envoyez-y le contenu du dossier `khadamat-backend` (le `Dockerfile` doit être à la racine du dépôt).
2. Ne mettez jamais de mot de passe dans le code : tout passe par des variables d'environnement.

## Étape 2 : base de données TiDB Cloud
1. Compte sur tidbcloud.com → **Create cluster → Starter** (gratuit) → région la plus proche (Europe).
2. **Connect** → « Connect with: General » → notez **Host**, **Port (4000)**, **Username**, et générez le **Password**.
3. Ouvrez **SQL Editor** et exécutez : `CREATE DATABASE khadamat;`
4. Votre `DB_URL` sera :
   `jdbc:mysql://HOST:4000/khadamat?sslMode=VERIFY_IDENTITY&useUnicode=true&characterEncoding=UTF-8`
   (remplacez HOST). `DB_USER` et `DB_PASSWORD` : ceux de l'étape 2.
5. **Plan B si Flyway échoue** : dans le SQL Editor, collez le contenu de `docs/schema_complet.sql` et exécutez-le, puis ajoutez la variable `FLYWAY_ENABLED=false` sur Render.

## Étape 3 : backend sur Render
1. Compte sur render.com (connexion avec GitHub) → **New → Blueprint** (ou **Web Service**) → choisissez votre dépôt. Le fichier `render.yaml` prépare tout, plan **Free**.
2. Renseignez `DB_URL`, `DB_USER`, `DB_PASSWORD`. `JWT_SECRET` et `CIN_ENCRYPTION_KEY` sont générés automatiquement.
3. Lancez le déploiement (5 à 10 minutes la première fois). Quand c'est « Live », notez l'adresse : `https://khadamat-api-xxxx.onrender.com`.
4. Test : ouvrez `https://VOTRE-ADRESSE/api/categories` dans un navigateur : vous devez voir les 4 catégories (patientez 1 min si le service dormait).

## Étape 4 : APK pour tout le monde
1. Dans `app/build.gradle`, remplacez `PRODUCTION_URL` par votre adresse Render, **avec `https://` et un `/` final**.
2. Suivez le paragraphe 4 de `GUIDE_TEST_ET_RENDU.md` pour générer `app-release.apk`.
3. Envoyez l'APK : les testeurs installent, créent un compte ou utilisent les comptes de démonstration, et tout est stocké dans TiDB.

## Si ça ne marche pas
- **L'application dit « connexion impossible »** : attendez 1 minute et réessayez (réveil de Render), puis vérifiez l'adresse de l'étape 4.
- **Render « Deploy failed »** : ouvrez l'onglet *Logs* et envoyez-moi les dernières lignes rouges.
- **Erreur de base de données au démarrage** : vérifiez `DB_URL` (HOST, port 4000, `sslMode=VERIFY_IDENTITY`), puis essayez le plan B.
