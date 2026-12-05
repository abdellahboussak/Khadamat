# KHADAMAT — Application Android (Java + XML)

Application de mise en relation clients / professionnels de services à domicile.
Elle communique avec le backend Spring Boot (dossier `khadamat-backend`) : **lancez d'abord le backend**.

## Ouvrir le projet
1. Android Studio > File > Open > le dossier qui contient directement `settings.gradle` et `app`.
2. Attendre la synchronisation Gradle (Internet requis la première fois).
3. Choisir un émulateur et lancer la configuration **app**.

## Adresse du serveur
Elle est définie dans `app/build.gradle` (deux builds) :
- **Debug** (bouton Run, émulateur) : `http://10.0.2.2:8080/` = le backend lancé sur votre PC.
- **Release** (l'APK à envoyer) : la ligne `PRODUCTION_URL` en haut du fichier. Mettez l'adresse donnée par Render (voir `HEBERGEMENT_GRATUIT.md`).

## Parcours de test complet (deux émulateurs ou deux sessions)
| Étape | Qui | Action |
|---|---|---|
| 1 | Client `client@khadamat.ma` / `Client#2026` | Rechercher, ouvrir un professionnel, choisir service + date + créneau, **Demander ce service**, saisir l'adresse |
| 2 | Professionnel `khadija@khadamat.ma` / `Pro#2026x` (le professionnel choisi) | **Demandes reçues** > ouvrir la demande > **Accepter** avec un prix |
| 3 | Client | **Mes réservations** > la demande est acceptée, le **code PIN** s'affiche |
| 4 | Professionnel | Le jour du rendez-vous : **Démarrer** (PIN), puis **Terminer** |
| 5 | Client | **Noter l'intervention** (1 à 5 étoiles) |
| 6 | Tous | Menu ⋮ > **Notifications** : chaque étape a prévenu l'autre personne |

Nouveau professionnel : s'inscrire, **Demander la vérification** (CIN type `AB123456`), puis l'administrateur
(`admin@khadamat.ma` / `Admin#2026`, via Swagger ou Postman) approuve : le professionnel apparaît alors dans les recherches.

## Cycle de vie (TP1)
`LoginActivity` écrit dans Logcat (filtre : `KhadamatCycleVie`) : onCreate, onStart, onResume, onPause, onStop, onDestroy.
