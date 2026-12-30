# Gamification Service (MS5)

Points, niveaux, badges et avatars des etudiants. Route Gateway : `/api/gamification/**` — port `8085`.

Ce service est un **client Eureka** : il s'enregistre au demarrage dans le serveur de decouverte
(voir le dossier `backend/0-Eureka-Server`) sous le nom `GAMIFICATION-SERVICE`, et expose sa sante via **Spring Boot Actuator**.

## Liens utiles (service lance en local)

| Quoi | Lien |
|------|------|
| Swagger (documentation de l'API) | http://localhost:8085/swagger-ui/index.html |
| **Dashboard Eureka** (le service doit apparaitre `UP`) | http://localhost:8761 |
| **Sante du service** (Actuator) | http://localhost:8085/actuator/health |
| Informations du service (Actuator) | http://localhost:8085/actuator/info |
| Metriques (Actuator) | http://localhost:8085/actuator/metrics |
| 2e instance (port 8095) : sante | http://localhost:8095/actuator/health |

## Lancer en local

Ordre important : **1) le serveur Eureka, 2) le service**.

1. Lancer le serveur Eureka (voir `backend/0-Eureka-Server/README.md`), disponible sur http://localhost:8761.
2. Lancer le service :

```bash
./mvnw spring-boot:run        # Linux / Mac
mvnw.cmd spring-boot:run      # Windows
```

Le service demarre sur http://localhost:8085 avec une base **H2 en mode fichier** (rien a installer) : les donnees sont gardees dans le dossier `data/` et **survivent a l'arret et au redemarrage** du service. Pour repartir de zero, arreter le service puis supprimer le dossier `data/`.
Les donnees disparaissent a l'arret ; les niveaux, badges et avatars par defaut sont recrees a chaque demarrage.

> Si Eureka n'est pas lance, le service demarre quand meme mais affiche des erreurs de connexion
> a `localhost:8761` dans la console, et n'apparait pas dans le dashboard.

## Endpoints

| Methode | URL | Description |
|---------|-----|-------------|
| GET | `/api/gamification/hello` | Test : renvoie "Hello gamification service" |
| POST | `/api/gamification/points` | Ajouter (`points` > 0) ou retirer (`points` < 0) des points `{studentId, points, reason, eventId}` |
| POST | `/api/gamification/actions` | Enregistrer une action `{studentId, actionType, teamId, eventId, points}` : points par defaut selon le type (PROFILE_COMPLETED 20, FIRST_CONTRIBUTION 30, ON_TIME_DELIVERABLE 50, PEER_HELP 15, REGULARITY 10), `eventId` deja traite ignore, `PROFILE_COMPLETED` et `FIRST_CONTRIBUTION` une seule fois (409 sinon) |
| GET | `/api/gamification/students/{studentId}/user-profile` | Etudiant = identite de MS2 (OpenFeign) + points, niveau, badges de MS5 ; 404 si inconnu de MS2, 503 si MS2 arrete, 502 si reponse illisible |
| GET | `/api/gamification/students/{studentId}` | Profil complet : points, niveau, badges, avatar |
| GET | `/api/gamification/students/{studentId}/points` | Total de points |
| GET | `/api/gamification/students/{studentId}/level` | Niveau actuel, niveau suivant, % de progression |
| GET | `/api/gamification/students/{studentId}/badges` | Badges obtenus (avec la date) |
| GET | `/api/gamification/students/{studentId}/transactions?page=0&size=20` | Historique pagine (size 1 a 100) |
| PUT | `/api/gamification/students/{studentId}/avatar` | Choisir un avatar, corps `{"avatarId": 2}` (si assez de points) |
| PUT | `/api/gamification/students/{studentId}/avatar/{avatarId}` | Ancienne URL, conservee pour compatibilite |
| GET | `/api/gamification/leaderboard?limit=10` | Classement des etudiants (limit 1 a 100) |
| GET | `/api/gamification/levels` · `/badges` · `/avatars` | Donnees de reference |
| GET | `/api/gamification/levels/{id}` | Consulter un niveau (404 si inconnu) |
| POST | `/api/gamification/levels` | Creer un niveau `{name, requiredPoints}` (409 si nom ou seuil deja pris) ; le niveau des etudiants est recalcule |
| PUT | `/api/gamification/levels/{id}` | Modifier un niveau (le niveau de base a 0 point garde son seuil, 409 sinon) ; niveaux des etudiants recalcules |
| DELETE | `/api/gamification/levels/{id}` | Supprimer un niveau, 204 ; 409 pour le niveau de base (0 point) ; niveaux des etudiants recalcules |
| POST | `/api/gamification/badges` | Creer un badge `{name, description, condition}` (ex. `POINTS>=200` ou `ACTION:PEER_HELP>=3`) |
| GET | `/api/gamification/badges/{id}` | Consulter un badge (404 si inconnu) |
| PUT | `/api/gamification/badges/{id}` | Modifier un badge `{name, description, condition}` : badges deja obtenus conserves, nouveaux etudiants eligibles servis, 409 si le nom est pris |
| DELETE | `/api/gamification/badges/{id}` | Supprimer un badge (retire aussi des etudiants qui l'avaient), 204 |
| GET | `/api/gamification/avatars/{id}` | Consulter un avatar (404 si inconnu) |
| POST | `/api/gamification/avatars` | Creer un avatar `{name, imageUrl, requiredPoints}` (`requiredPoints` >= 0, 409 si le nom existe) |
| PUT | `/api/gamification/avatars/{id}` | Modifier un avatar (les etudiants qui l'ont choisi le gardent) |
| DELETE | `/api/gamification/avatars/{id}` | Supprimer un avatar, 204 ; 409 si un etudiant l'a choisi |
| POST | `/api/gamification/teams` | Creer une equipe `{groupId, name, emblem}` (id = groupId, 409 si existe) |
| PUT | `/api/gamification/teams/{id}` | Modifier nom et embleme `{name, emblem}` |
| DELETE | `/api/gamification/teams/{id}` | Supprimer une equipe, 204 (l'historique de points des etudiants est conserve ; l'equipe disparait des classements) |
| GET | `/api/gamification/teams/{id}` | Equipe + total de points, niveau, niveau suivant, points manquants, % de progression |
| GET | `/api/gamification/teams` | Lister les equipes |
| GET | `/api/gamification/teams/{id}/contributions` | Points et % de chaque membre dans l'equipe |
| GET | `/api/gamification/teams/leaderboard?limit=10` | Classement des equipes par points (limit 1 a 100) |
| POST | `/api/gamification/points` | Champ optionnel `teamId` : rattache les points a une equipe (creee automatiquement si absente) |

```bash
curl -X POST http://localhost:8085/api/gamification/points \
  -H "Content-Type: application/json" \
  -d '{"studentId": 1, "points": 120, "reason": "COURSE_COMPLETED", "eventId": "evt-1"}'

curl http://localhost:8085/api/gamification/students/1
```

## Regles

- Niveau = le plus haut `Level` dont `requiredPoints` <= total de points.
- Badge : condition `POINTS>=N` (total de points) ou `ACTION:TYPE>=N` (au moins N actions du type, N >= 1), attribue automatiquement. Badges d'actions par defaut : Profil complet, Premiere contribution, Toujours a l'heure (3 livrables), Esprit d'entraide (3 aides), Regularite (5). A la creation d'un badge, les etudiants qui remplissent deja la condition le recoivent.
- Retrait de points : `points` negatif. Refuse (409) si le total devient negatif ; `points = 0` est refuse (400). Les badges deja obtenus sont conserves.
- `eventId` : un meme evenement n'est applique qu'une seule fois (utile pour RabbitMQ). Garanti aussi par une contrainte d'unicite en base ; un `eventId` vide est traite comme absent.
- Un badge ne peut etre attribue qu'une fois a un etudiant (contrainte d'unicite `studentId` + `badgeId`).
- Codes d'erreur : 400 (requete invalide), 404 (etudiant, badge, avatar ou equipe introuvable), 409 (conflit : points insuffisants, badge ou avatar existant, avatar encore utilise).
- Base de donnees : H2 (validee par l'enseignante). Le driver PostgreSQL, inutilise, a ete retire du `pom.xml`.

## Enregistrement dans Eureka (ce qui a ete fait)

Le service est devenu un **client Eureka** : il s'enregistre sous son nom logique
(`spring.application.name=gamification-service`, affiche `GAMIFICATION-SERVICE` dans Eureka),
envoie un heartbeat toutes les 30 secondes, et les autres services peuvent le retrouver par ce nom,
sans adresse IP ecrite en dur.

### 1. `pom.xml`

- Propriete `spring-cloud.version` = `2025.1.3` (version de Spring Cloud compatible avec Spring Boot 4.0.x / 4.1.x ;
  l'atelier cite `2025.0.0`, qui est pour Spring Boot 3.5).
- Dependances ajoutees : `spring-cloud-starter-netflix-eureka-client` et `spring-boot-starter-actuator`.
- Bloc `dependencyManagement` important le BOM `spring-cloud-dependencies`.

### 2. `application.properties`

```properties
# Eureka
eureka.client.service-url.defaultZone=http://localhost:8761/eureka
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.prefer-ip-address=true
eureka.client.healthcheck.enabled=true

# Actuator
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=always
management.info.env.enabled=true
info.app.name=Gamification
info.app.version=1.0.0
```

- `eureka.client.healthcheck.enabled=true` : Eureka recoit le statut reel calcule par `/actuator/health`
  (si un composant tombe, le service passe `DOWN` dans Eureka et n'est plus propose aux autres services).
- `management.endpoint.health.show-details=always` : `/actuator/health` affiche le detail des composants.

### 3. Verification

1. Lancer Eureka puis le service, attendre environ 30 secondes, **recharger** http://localhost:8761
   (la page ne se rafraichit pas toute seule) : `GAMIFICATION-SERVICE` apparait avec le statut **UP**.
2. Ouvrir http://localhost:8085/actuator/health : `"status":"UP"` avec les composants
   `db` (H2), `diskSpace`, `discoveryComposite` (dont `eureka`), `livenessState`, `readinessState`, `ping`...
3. Le composant `discoveryComposite` > `eureka` indique `"GAMIFICATION-SERVICE": 2` quand deux instances tournent.

### 4. Lancer une 2e instance (montee en charge)

- **IntelliJ** : Run > Edit Configurations, dupliquer la configuration de `GamificationServiceApplication`
  (Copy Configuration), puis Modify options > Add VM options et saisir `-Dserver.port=8095 -DDB_URL=jdbc:h2:file:./data/gamification_db_2` (un fichier H2 ne peut etre ouvert que par une seule instance).
- **Ligne de commande** : `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8095 --DB_URL=jdbc:h2:file:./data/gamification_db_2"`

Resultat attendu dans le dashboard : `GAMIFICATION-SERVICE` avec **2 instances** (ports 8085 et 8095), toutes deux `UP`.
Chaque instance a son propre fichier H2, donc ses propres donnees.

![Dashboard Eureka](docs/eureka-dashboard.png)

## Reste a faire

- Listener RabbitMQ pour l'evenement `CourseCompleted` (queue `gamification.queue`, cle `course.completed`) :
  il devra appeler `GamificationService.addPoints(...)` avec l'`eventId` de l'evenement.

## Communication synchrone avec MS2 (OpenFeign, Atelier 3)

MS5 est **consommateur** : il appelle `user-service` (MS2, nom Eureka `USER-SERVICE`) sans URL ni port ecrits en dur.

- `client/UserClient` : `@FeignClient(name = "user-service")` + `GET /api/profiles/{id}` ; DTO `UserProfile`.
- `@EnableFeignClients` sur `GamificationServiceApplication`, dependance `spring-cloud-starter-openfeign`.
- Endpoint : `GET /api/gamification/students/{studentId}/user-profile` (identite MS2 + gamification MS5). L'`studentId` de MS5 est l'`id` du profil MS2.
- Erreurs : `FeignException.NotFound` -> 404, `RetryableException` ou statut 503 -> 503, `DecodeException` -> 502.
- Chaque appel Feign s'affiche dans la console (`---> GET http://user-service/api/profiles/1`).

Test manuel : demarrer MySQL (XAMPP), Eureka, MS2 puis MS5 ; creer un profil dans MS2 (`POST /api/profiles`), ajouter des points a cet id dans MS5, puis appeler l'endpoint ci-dessus.

## Communication asynchrone avec RabbitMQ (Atelier RabbitMQ)

MS5 est **consommateur** : il ecoute `gamification.queue` (declaree par MS5, durable), liee a l'exchange `platform.events` avec la cle `course.completed` (evenement `CourseCompleted` de MS3).

- `config/RabbitMQConfig` : queue, exchange topic `platform.events` et liaison.
- `consumer/CourseCompletedConsumer` : `@RabbitListener` sur la queue ; lit le JSON `CourseCompleted` et attribue des points (`gamification.course-completed-points`, 50 par defaut, raison `COURSE_COMPLETED`), ce qui met a jour niveau et badges. Un `eventId` deja traite est ignore ; un message incomplet est rejete sans etre rejoue ; 3 essais en cas d'erreur technique.
- `consumer/AttendanceRecordedConsumer` : ecoute `gamification.attendance` (cle `attendance.recorded`, MS7) ; message `{ "sessionId": 7, "userId": 3, "attended": true }` (+ `eventId` optionnel) ; si `attended` = true, enregistre une action `REGULARITY` (10 points, badge Regularite apres 5 presences). Sans `eventId`, la cle d'idempotence est `attendance-{sessionId}-{userId}` : une meme presence n'est comptee qu'une fois ; `attended` = false est ignore.
- `event/CourseCompletedEvent` : `{ "eventId": "c1", "studentId": 1, "courseId": 10, "teamId": 4 }` (`teamId` optionnel). Test manuel : publier avec la propriete `content_type = application/json`.
- Connexion : `spring.rabbitmq.*` (variables `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`).
- Les tests (`mvnw test`) n'ont pas besoin de RabbitMQ.

Lancer RabbitMQ avec Docker (interface web : http://localhost:15672, `guest` / `guest`) :

```bash
docker run -d --name jobboard-rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4.3-management
```

Ordre de demarrage : RabbitMQ, Eureka, **MS5** (cree la queue), puis le producteur. Test sans producteur : dans l'interface RabbitMQ, **Queues and Streams > gamification.queue > Publish message** ; le texte apparait dans la console de MS5.

### Evenement de MS6 : sondage cloture (`feedback.survey.completed`)

Quand un sondage est cloture, MS6 publie un message sur `platform.events` (cle `feedback.survey.completed`) sans attendre de reponse ; MS5 le recoit quand il est pret. Une panne de MS5 n'empeche donc pas MS6 de cloturer un sondage : le message attend dans la file.

- Queue : `gamification.feedback` (durable, avec queue morte), liee a `platform.events` avec la cle `feedback.survey.completed`.
- Message (JSON) : `{ "eventId": "...", "surveyId": 1, "groupName": "Equipe 3", "responseCount": 4, "averageScore": 4.25 }`. Aucun identifiant d'etudiant : les reponses sont anonymes, les points vont a **l'equipe** et non a une personne.
- `consumer/SurveyCompletedConsumer` + `service/TeamBonusService` : l'equipe est retrouvee avec `groupName` (par son nom, sans tenir compte des majuscules, ou par son numero : `Equipe 3`, `Groupe 3`, `Team 3`). Points = moyenne des scores x 10 (reglable avec `gamification.survey-points-per-score`), soit 10 a 50 points, enregistres dans la table `team_bonus`. Le total de l'equipe (`GET /teams/{id}` et classement) = points de ses membres + bonus d'equipe.
- Doublons : un meme `eventId` n'est applique qu'une fois (contrainte d'unicite). Sondage sans reponse : aucun point.
- Rejet vers la queue morte : message incomplet (`eventId`, `surveyId`, `groupName`, `responseCount`, `averageScore` obligatoires), moyenne hors de 0..5, ou aucune equipe ne correspond a `groupName`.
- Type du message : MS6 envoie un en-tete `__TypeId__` qui designe une classe absente de MS5. Le convertisseur JSON utilise donc le type du parametre du `@RabbitListener` (`TypePrecedence.INFERRED`, valeur par defaut), verifie par un test.
- Test manuel sans MS6 : dans RabbitMQ (http://localhost:15672), exchange `platform.events` > Publish message, `Routing key` = `feedback.survey.completed`, propriete `content_type` = `application/json`, corps ci-dessus ; l'equipe (`groupName`) doit exister dans MS5.

### Messages rejetes : queue morte (dead-letter)

Un message invalide (champs obligatoires manquants) ou en echec apres 3 essais est **rejete sans etre rejoue** ; il part dans `gamification.dead-letter` (via l'exchange `gamification.dlx`) au lieu d'etre perdu. Les queues `gamification.queue`, `gamification.attendance` et `gamification.feedback` portent les arguments `x-dead-letter-exchange` et `x-dead-letter-routing-key`.

- Consulter : interface RabbitMQ > Queues and Streams > `gamification.dead-letter` > **Get messages** (l'en-tete `x-death` donne la cause).
- Si les queues existaient deja sans ces arguments, RabbitMQ refuse de les redeclarer (`PRECONDITION_FAILED`) : supprimer `gamification.queue` et `gamification.attendance` dans l'interface (bouton **Delete**), puis redemarrer MS5.


## Docker (lot 6B)

`docker compose up --build` (fichier `docker-compose.yml` a la racine du projet) lance dans un seul reseau Docker : RabbitMQ, Eureka, la Gateway et MS5. MS5 utilise sa base H2 embarquee (validee par l'enseignante), qui tourne dans le conteneur de MS5 : rien d'autre a installer. La base est un fichier H2 stocke dans le volume Docker `gamification-data` : les donnees **survivent a l'arret et au redemarrage** du conteneur (`docker compose down` les garde ; seul `docker compose down -v` les efface). Les niveaux, badges et avatars par defaut ne sont crees que si les tables sont vides. MS5 attend que RabbitMQ soit pret (healthcheck) avant de demarrer.

Variables d'environnement (valeurs par defaut = lancement local) :

| Variable | Defaut | Role |
|----------|--------|------|
| `EUREKA_URL` | `http://localhost:8761/eureka` | Adresse du serveur Eureka |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | RabbitMQ |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest` / `guest` | Identifiants RabbitMQ |
| `SERVER_PORT` | `8085` | Port du service |

Le `Dockerfile` de MS5 copie simplement le jar : compiler d'abord (`mvnw.cmd package -DskipTests`) evite tout telechargement Maven dans Docker.

Lancement complet (depuis la racine du projet) :

```
cd backend\0-Eureka-Server && mvnw.cmd package -DskipTests && cd ..\0-API-Gateway && mvnw.cmd package -DskipTests && cd "..\5-Gamification Engine" && mvnw.cmd package -DskipTests && cd ..\..
docker compose up --build
```

Arret : `docker compose down`.

## Monitoring : Prometheus et Grafana (lot 6E)

- Dependance `micrometer-registry-prometheus` et endpoint `prometheus` expose : http://localhost:8085/actuator/prometheus
- Metriques techniques (JVM, requetes HTTP) fournies par Spring Boot, plus **metriques metier** (classe `GamificationMetrics`, jauges lues dans la base a chaque collecte) :

| Metrique | Sens |
|----------|------|
| `gamification_students` | Etudiants ayant un profil |
| `gamification_points_distributed` | Somme des points de tous les etudiants |
| `gamification_badges_awarded` | Badges obtenus |
| `gamification_transactions` | Mouvements de points (ajouts et retraits) |
| `gamification_teams` | Equipes |
| `gamification_actions{type=...}` | Actions enregistrees, par type |

- `docker compose up --build` lance aussi Prometheus (http://localhost:9090/targets, cible `gamification-service` en `UP`) et Grafana (http://localhost:3000, `admin` / `admin`). La source de donnees Prometheus et le tableau de bord **MS5 - Gamification Engine** sont crees automatiquement (dossier `monitoring/`).
- Pour voir bouger les courbes : ajouter des points ou enregistrer des actions dans Swagger, puis regarder le tableau de bord (rafraichi toutes les 10 secondes).

## Securite : Keycloak (lot 8)

MS5 est un **resource server** : il valide lui-meme le jeton JWT delivre par Keycloak (realm `jobboard`, partage par toute l'equipe : fichier `backend/7-Scheduling Service/keycloak/jobboard-realm.json`, client `jobboard-client`, roles `ADMIN`, `TUTOR`, `STUDENT`). Sans jeton : **401**. Avec un role insuffisant : **403**.

| Action | Roles autorises |
|--------|-----------------|
| `GET /api/gamification/**` (lecture) | tout utilisateur connecte |
| `POST /points`, `POST /actions` | TUTOR, ADMIN |
| `PUT /students/{id}/avatar` (choisir son avatar) | STUDENT, ADMIN |
| `POST` et `PUT /teams` | TUTOR, ADMIN |
| `DELETE /teams/{id}` | ADMIN |
| `POST`, `PUT`, `DELETE` sur `/badges`, `/levels`, `/avatars` | ADMIN |
| `/api/gamification/hello`, `/actuator/health`, `/actuator/prometheus`, Swagger (`/swagger-ui/**`, `/v3/api-docs/**`), console H2 | public |

Les evenements RabbitMQ (CourseCompleted, attendance.recorded, feedback.survey.completed) ne passent pas par HTTP : ils ne sont pas concernes.

### Obtenir un jeton (utilisateurs de demonstration : `admin`, `tutor`, `student`, mot de passe = nom)

Keycloak doit tourner : `docker compose up keycloak` (http://localhost:8180, admin / admin). Puis :

```
curl -s http://localhost:8180/realms/jobboard/protocol/openid-connect/token -d grant_type=password -d client_id=jobboard-client -d username=admin -d password=admin
```

Copier la valeur du champ `access_token`. Dans Swagger (MS5 http://localhost:8085/swagger-ui/index.html ou Gateway http://localhost:8089/swagger-ui.html), bouton **Authorize** : coller le jeton (sans le mot `Bearer`).

Demonstration : sans jeton `GET /levels` donne 401 ; avec le jeton de `student`, `POST /badges` donne 403 ; avec le jeton de `admin`, il donne 201.

### Configuration

| Variable | Defaut | Role |
|----------|--------|------|
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/jobboard` | Adresse publique de Keycloak (champ `iss` du jeton) |
| `KEYCLOAK_JWKS` | `http://localhost:8180/realms/jobboard/protocol/openid-connect/certs` | Adresse utilisee par MS5 pour lire les cles publiques (dans Docker : `http://keycloak:8180/...`) |
| `SECURITY_ENABLED` | `true` | `false` desactive l'authentification (developpement sans Keycloak) |

- Roles : lus dans `realm_access.roles` du jeton et transformes en `ROLE_xxx` (classe `SecurityConfig`).
- Communication synchrone : quand MS5 appelle MS2 avec OpenFeign, `FeignAuthInterceptor` transmet le jeton recu. Un autre service qui appelle MS5 (ex. MS6 vers `/students/{id}`) doit aussi transmettre l'en-tete `Authorization`.
- Swagger : le schema `bearerAuth` (jeton JWT) est declare dans `OpenApiConfig`.

