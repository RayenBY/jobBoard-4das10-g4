# MS2 · User / Profiling Service (user-service)

Gestion des profils des apprenants : informations de profil, intérêts, compétences et style d'apprentissage.
Port `8082`. Accessible via la **Gateway commune** (port `8089`) : `/api/users/**`, `/api/profiles/**`, `/api/skills/**` et `/api/interests/**`.

Ce service est un **client Eureka** : il s'enregistre au démarrage dans le serveur de découverte
(voir le dossier `backend/0-Eureka-Server`) sous le nom `USER-SERVICE`, et expose sa santé via **Spring Boot Actuator**.

| | |
|---|---|
| Nom Eureka | `USER-SERVICE` (`spring.application.name: user-service`) |
| Routes Gateway | `/api/users/**`, `/api/profiles/**`, `/api/skills/**`, `/api/interests/**` |
| Base de données | MySQL `user_db` (créée automatiquement si elle n'existe pas) |
| Port | `8082` (2e instance : `8092`) |
| Stack | Java 17+, Spring Boot 4.1.1, Spring Cloud 2025.1.3, Spring Data JPA, Eureka client, Config client, OpenFeign, RabbitMQ (Spring AMQP), Spring Security (Keycloak), springdoc (Swagger) |

## Liens utiles (service lancé en local)

| Quoi | Lien |
|------|------|
| Test du service | http://localhost:8082/api/users/hello |
| **Swagger UI** | http://localhost:8082/swagger-ui/index.html |
| **Dashboard Eureka** (le service doit apparaître `UP`) | http://localhost:8761 |
| **Santé du service** (Actuator) | http://localhost:8082/actuator/health |
| Informations du service (Actuator) | http://localhost:8082/actuator/info |
| Métriques (Actuator) | http://localhost:8082/actuator/metrics |
| Requêtes HTTP traitées (Actuator) | http://localhost:8082/actuator/metrics/http.server.requests |
| Métriques pour Prometheus (Actuator) | http://localhost:8082/actuator/prometheus |
| Niveaux de logs (Actuator) | http://localhost:8082/actuator/loggers |
| 2e instance (port 8092) : test | http://localhost:8092/api/users/hello |
| 2e instance (port 8092) : santé | http://localhost:8092/actuator/health |
| **Test via la Gateway** | http://localhost:8089/api/users/hello |
| **Swagger unifié (Gateway)** | http://localhost:8089/swagger-ui.html, puis choisir **User Profiling** |

## Lancer en local

Ordre important : **1) MySQL, 2) le serveur Eureka, 3) le service**. Pour les tokens, lancer aussi Keycloak (voir [Sécurité avec Keycloak](#sécurité-avec-keycloak)).

1. Démarrer MySQL (sans MySQL, le service ne démarre pas).
2. Lancer le serveur Eureka (voir `backend/0-Eureka-Server/README.md`), disponible sur http://localhost:8761.
3. Lancer le service, soit depuis IntelliJ (bouton ▶ sur `UserServiceApplication`), soit depuis le dossier
   `backend/0-Eureka-Server` (on utilise son Maven Wrapper) :

```bash
.\mvnw.cmd -f "..\2-User-Profiling\pom.xml" spring-boot:run
```

> Si Eureka n'est pas lancé, le service démarre quand même mais affiche des erreurs de connexion
> à `localhost:8761` dans la console, et n'apparaît pas dans le dashboard.
> Même chose pour le Config Server (import `optional:`).

**Eureka sur un autre PC** : définir `EUREKA_URL` avant le lancement, sans modifier aucun fichier :

```bash
$env:EUREKA_URL="http://ADRESSE-IP:8761/eureka"
```

### Variables d'environnement

| Variable | Valeur par défaut |
|---|---|
| `SERVER_PORT` | `8082` |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `user_db` |
| `DB_USER` / `DB_PASSWORD` | `root` / *(vide)* |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `CONFIG_SERVER_URL` | `http://localhost:8888` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest` / `guest` |
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/jobboard` |
| `KEYCLOAK_JWKS` (clés publiques) | `http://localhost:8180/realms/jobboard/protocol/openid-connect/certs` |

## Endpoints

| Méthode | URL | Rôle | Description |
|---------|-----|------|-------------|
| GET | `/api/users/hello` | public | Test : renvoie `hello microservice (instance port 8082)` (le port de l'instance qui répond) |
| GET | `/api/users/cards/hello` | connecté | Appel synchrone (OpenFeign) : renvoie le hello de MS1 Student Cards |
| POST | `/api/profiles` | STUDENT | Créer un profil (`201`, `400`, `409` si le compte a déjà un profil) |
| GET | `/api/profiles/me` | connecté | Mon profil : du token (`sub` = `accountId`) à l'`id` numérique (`200`, `404` si le compte n'a pas de profil) |
| GET | `/api/profiles/{id}` | connecté | Consulter un profil, avec ses compétences et intérêts (`200`, `404`) |
| GET | `/api/profiles/{id}/progress` | connecté | Points, niveau et badges : appel synchrone (OpenFeign) à MS5 Gamification (`200`, `404`, `503` si Gamification est arrêté) |
| GET | `/api/profiles?ids=1,2,3` | TUTOR, ADMIN | Plusieurs profils ; sans `ids`, tous les profils (`200`) |
| PUT | `/api/profiles/{id}` | propriétaire, ADMIN | Modifier un profil ; `accountId` ne change jamais ; publie `profile.updated` (`200`, `400`, `404`) |
| PUT | `/api/profiles/{id}/skills` | propriétaire | Remplacer les compétences du profil : niveau de 1 à 5 (`200`, `400`, `404`) |
| PUT | `/api/profiles/{id}/interests` | propriétaire | Remplacer les intérêts du profil (`200`, `400`, `404`) |
| DELETE | `/api/profiles/{id}` | propriétaire, ADMIN | Supprimer un profil, avec ses compétences et intérêts (`204`, `404`) |
| GET | `/api/skills` | connecté | Catalogue des compétences (`200`) |
| POST | `/api/skills` | TUTOR, ADMIN | Ajouter une compétence au catalogue (`201`, `400`, `409`) |
| DELETE | `/api/skills/{id}` | TUTOR, ADMIN | Supprimer une compétence du catalogue (`204`, `404`, `409` si un profil l'utilise) |
| GET | `/api/interests` | connecté | Catalogue des intérêts (`200`) |

« Connecté » : n'importe quel token valide. Sans token : `401`. Mauvais rôle, ou profil de quelqu'un d'autre : `403`.

## Enregistrement dans Eureka (ce qui a été fait)

Le service est un **client Eureka** : il s'enregistre sous son nom logique
(`spring.application.name=user-service`, affiché `USER-SERVICE` dans Eureka),
envoie un heartbeat toutes les 30 secondes, et les autres services (MS3, MS4…) peuvent le retrouver
par ce nom (`lb://USER-SERVICE`), sans adresse IP écrite en dur.

### 1. `pom.xml`

- Propriété `spring-cloud.version` = `2025.1.3` (version de Spring Cloud compatible avec Spring Boot 4.1.x).
- Dépendances : `spring-cloud-starter-netflix-eureka-client` et `spring-boot-starter-actuator`.
- Bloc `dependencyManagement` important le BOM `spring-cloud-dependencies`.

### 2. Classe principale

Annotations `@EnableDiscoveryClient` (rôle de client Eureka) et `@EnableFeignClients` (appels OpenFeign vers MS1 Student Cards)
sur `UserServiceApplication`.

### 3. `application.properties`

```properties
eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.client.healthcheck.enabled=true
eureka.instance.prefer-ip-address=true

management.endpoints.web.exposure.include=health,info,metrics,loggers,prometheus
management.endpoint.health.show-details=always
management.info.env.enabled=true

info.app.name=User / Profiling
info.app.version=1.0.0
info.app.description=Microservice de gestion des profils, interets, competences et styles d'apprentissage
info.app.team=The Skill Weavers
```

- `fetch-registry: true` : le service récupère la liste des services, nécessaire pour appeler `student-card-service` avec OpenFeign.
- `healthcheck.enabled: true` : Eureka reçoit le statut réel calculé par `/actuator/health`
  (si MySQL tombe, le service passe `DOWN` dans Eureka et n'est plus proposé aux autres services).
- `show-details: always` : `/actuator/health` affiche le détail des composants (`db`, `diskSpace`, `profile`…).
- `info.env.enabled: true` : publie les propriétés `info.*` dans `/actuator/info`.

### 4. Lancer une 2e instance (montée en charge)

Depuis `backend/0-Eureka-Server` :

```bash
.\mvnw.cmd -f "..\2-User-Profiling\pom.xml" spring-boot:run "-Dspring-boot.run.arguments=--server.port=8092"
```

Ou dans IntelliJ : *Run → Edit Configurations* → dupliquer `UserServiceApplication`, puis dans
*Modify options → Program arguments* mettre `--server.port=8092`.

Résultat attendu dans le dashboard : `USER-SERVICE` avec **2 instances** (ports 8082 et 8092), toutes deux `UP`.

### 5. Vérification

1. Lancer Eureka puis le service, attendre environ 30 secondes, **recharger** http://localhost:8761
   (la page ne se rafraîchit pas toute seule) : `USER-SERVICE` apparaît avec le statut **UP**.
2. Ouvrir http://localhost:8082/actuator/health : `"status":"UP"`.
3. Ouvrir http://localhost:8082/actuator/info : nom, version, description et équipe du service.

## Observabilité avec Actuator

- **HealthIndicator personnalisé** : la classe `config/ProfileHealthIndicator` ajoute un composant `profile`
  dans `/actuator/health`. Avec Spring Boot 4, les classes `Health` et `HealthIndicator` sont dans le package
  `org.springframework.boot.health.contributor` (et non plus `org.springframework.boot.actuate.health`).
- **`/actuator/info`** renvoie :

```json
{"app":{"name":"User / Profiling","version":"1.0.0",
"description":"Microservice de gestion des profils, interets, competences et styles d'apprentissage","team":"The Skill Weavers"}}
```

- **`/actuator/metrics/http.server.requests`** : après plusieurs appels à `/api/users/hello`, la mesure `COUNT`
  donne le nombre de requêtes traitées et `MAX` la durée de la plus lente.
  `?tag=status:200` ne compte que les requêtes réussies.

## Atelier API Gateway

Le service est accessible via la **Gateway commune** (`backend/0-API-Gateway`, port `8089`).

Ordre de lancement : **MySQL** → **Eureka** → **MS2 (8082 et 8092)** → **Gateway**.

```bash
# depuis backend/0-API-Gateway
.\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
```

> Si le port 8089 est occupé : `$env:SERVER_PORT="8888"` avant de lancer la Gateway.

### Partie 2 - Routes statiques

Une route statique envoie les requêtes vers une **adresse écrite en dur**.

- **Méthode 1 (Java)** : un bean `RouteLocator` dans la Gateway (exemple commenté dans `GatewayApplication`) :

```java
.route("user-profiling", r -> r.path("/api/users/**", "/api/profiles/**")
        .uri("http://localhost:8082"))
```

- **Méthode 2 (properties)** : la même route dans `application.properties` :

```properties
spring.cloud.gateway.server.webflux.routes[N].id=USER-PROFILING-STATIC
spring.cloud.gateway.server.webflux.routes[N].uri=http://localhost:8082
spring.cloud.gateway.server.webflux.routes[N].predicates[0]=Path=/api/users/**,/api/profiles/**
```

- **Limite** : l'adresse est fixe. Si le service change de port ou lance une 2e instance (8092),
  la route ne suit pas : toutes les requêtes vont sur 8082.

### Partie 3 - Route dynamique et load balancing

Lignes ajoutées dans `0-API-Gateway/src/main/resources/application.properties` (routes 12 et 13) :

```properties
spring.cloud.gateway.server.webflux.routes[12].id=USER-PROFILING
spring.cloud.gateway.server.webflux.routes[12].uri=lb://user-service
spring.cloud.gateway.server.webflux.routes[12].predicates[0]=Path=/api/users/**,/api/profiles/**,/api/skills/**,/api/interests/**
```

`lb://user-service` : la Gateway demande à **Eureka** où se trouvent les instances de `USER-SERVICE`,
puis répartit les requêtes entre elles. Deux instances sont lancées : **8082** et **8092**.

| Statique (`http://localhost:8082`) | Dynamique (`lb://user-service`) |
|---|---|
| adresse fixe écrite en dur | nom du service, résolu par Eureka |
| une seule instance | plusieurs instances, load balancing |
| à modifier si le port change | s'adapte automatiquement |

#### Algorithme par défaut : Round Robin

10 appels à http://localhost:8089/api/users/hello (résultat obtenu) :

```
8082, 8092, 8082, 8092, 8082, 8092, 8082, 8092, 8082, 8092
```

Les logs TRACE de la Gateway (`ReactiveLoadBalancerClientFilter`) confirment l'alternance :
`url before: lb://user-service/...` puis `url chosen: http://...:8082/...`, puis `...:8092/...`.

**Réponse :** les requêtes alternent strictement entre les deux instances.
L'algorithme par défaut de **Spring Cloud LoadBalancer** est le **Round Robin** (`RoundRobinLoadBalancer`).

#### Algorithme Random pour User Profiling

Nouvelle classe `0-API-Gateway/src/main/java/com/esprit/gateway/UserServiceLoadBalancerConfig.java` :

```java
@Configuration
@LoadBalancerClient(name = "user-service", configuration = RandomLoadBalancerConfig.class)
public class UserServiceLoadBalancerConfig { }
```

- `@LoadBalancerClient(name = "user-service", ...)` applique la configuration **seulement** à `user-service` ;
  les autres microservices gardent leur algorithme.
- `RandomLoadBalancerConfig` (déjà présent dans la Gateway) déclare un `RandomLoadBalancer`
  qui choisit une instance **au hasard**.

12 appels après la configuration Random (résultat obtenu) :

```
8082, 8082, 8092, 8092, 8092, 8082, 8092, 8092, 8082, 8082, 8082, 8082
```

| | Round Robin (défaut) | Random |
|---|---|---|
| Choix de l'instance | à tour de rôle | au hasard |
| Ordre observé | 8082, 8092, 8082, 8092... | 8082, 8082, 8092, 8092, 8092... |
| Répartition | parfaitement égale | égale en moyenne seulement |

### Partie 4 - Documentation Swagger et tests Postman

Le service utilise `springdoc-openapi-starter-webmvc-ui` (3.1.0, compatible Spring Boot 4),
avec les annotations `@Tag`, `@Operation` et `@ApiResponse` dans `HelloController`.

Dans la Gateway : route `USER-PROFILING-DOCS` (`/users/v3/api-docs` réécrit en `/v3/api-docs`)
et entrée `springdoc.swagger-ui.urls[6]` = **User Profiling** dans le portail unifié.

| Quoi | Lien |
|---|---|
| Swagger du service | http://localhost:8082/swagger-ui/index.html |
| Doc OpenAPI via la Gateway | http://localhost:8089/users/v3/api-docs |
| Swagger unifié (Gateway) | http://localhost:8089/swagger-ui.html, puis choisir **User Profiling** |

**Postman :** collection `docs/UserProfiling-ApiGateway.postman_collection.json`
(variables `gateway` = `http://localhost:8089` et `ms2` = `http://localhost:8082`).

| Requête | URL |
|---|---|
| Hello via Gateway | `{{gateway}}/api/users/hello` |
| Documentation OpenAPI via Gateway | `{{gateway}}/users/v3/api-docs` |
| Hello direct (sans Gateway) | `http://localhost:8082/api/users/hello` |
| Dossier *Profils* : création, consultation, modification, compétences, intérêts, suppression | `{{gateway}}/api/profiles...` |
| Dossier *Catalogues* : compétences et intérêts | `{{ms2}}/api/skills`, `{{ms2}}/api/interests` |

## Atelier 3 - Communication synchrone (OpenFeign)

MS2 (consommateur) appelle **MS1 Student Cards** (fournisseur) avec OpenFeign et attend sa réponse avant de répondre au client.

```
Client -> Gateway :8089 -> MS2 :8082 -> (OpenFeign + Eureka) -> Student Cards :8081
```

La Gateway sert d'entrée. Ensuite, MS2 trouve Student Cards par son **nom Eureka** et l'appelle directement, sans adresse ni port écrits en dur.

| Élément | Où |
|---|---|
| Activation des clients Feign | `@EnableFeignClients` sur `UserServiceApplication` |
| Client Feign | `client/StudentCardClient` : `student-card-service`, `GET /api/cards/hello` |
| Endpoint | `controller/HelloController` : `GET /api/users/cards/hello` |
| Logs des appels Feign | `application.properties` : `logger-level=basic` et niveau `DEBUG` sur le package `client` |

### Test

Ordre de lancement : **MySQL** → **Eureka** → **Student Cards** → **MS2** → **Gateway**.

Ouvrir http://localhost:8089/api/users/cards/hello (résultat obtenu) :

```json
{"port":"8081","message":"Hello student cards service","timestamp":"2026-12-25T20:59:53.494799500","service":"student-card-service"}
```

Console de MS2 :

```
[StudentCardClient#hello] ---> GET http://student-card-service/api/cards/hello HTTP/1.1
[StudentCardClient#hello] <--- HTTP/1.1 200 (167ms)
```

> Juste après le démarrage, une erreur 503 est possible : la liste des services est actualisée toutes les 30 secondes.

### Gestion des erreurs

| Cas | Réponse de MS2 |
|---|---|
| Student Cards répond 404 | `404` |
| Réponse de Student Cards illisible | `502` |
| Student Cards arrêté ou absent d'Eureka | `503` |

Avec Student Cards arrêté (résultat obtenu, HTTP 503) :

```
Microservice Student Cards indisponible : Connection refused: getsockopt executing GET http://student-card-service/api/cards/hello
```

## Appel synchrone à Gamification (OpenFeign)

`GET /api/profiles/{id}/progress` affiche la progression d'un étudiant. MS2 possède le profil, mais pas les points :
il les demande à **MS5 Gamification** et attend la réponse. Le token de l'utilisateur est transmis (`config/FeignAuthConfig`).

```
Client -> Gateway :8089 -> MS2 :8082 -> (OpenFeign + Eureka) -> Gamification :8085
```

```json
{"profileId":1,"firstName":"Lina","lastName":"Trabelsi","totalPoints":120,"level":"Apprentice","badges":["First Steps","Explorer","Champion"]}
```

| Classe | Rôle |
|---|---|
| `client/GamificationClient` | `gamification-service`, `GET /api/gamification/students/{studentId}` |
| `service/ProgressService` | vérifie le profil, appelle Gamification et réunit les deux |

| Cas | Réponse de MS2 |
|---|---|
| Profil inconnu | `404`, sans appeler Gamification |
| Étudiant sans points (Gamification répond 404) | `200` avec 0 point |
| Réponse de Gamification illisible | `502` |
| Gamification arrêté, absent d'Eureka ou trop lent (3 s pour se connecter, 5 s pour répondre) | `503` ; les autres endpoints de MS2 fonctionnent |

## Communication asynchrone (RabbitMQ)

Quand un profil est modifié (`PUT /api/profiles/{id}`), MS2 **publie** l'événement `profile.updated` et répond sans attendre.
**Student Cards** le **consomme** et met à jour le nom et la photo de la carte.

```
PUT /api/profiles/1 -> MS2 -> exchange platform.events -> queue student-cards.profile-updated -> Student Cards
```

| Élément | Valeur |
|---|---|
| Exchange (topic) | `platform.events` |
| Routing key | `profile.updated` |
| Queue (créée par Student Cards) | `student-cards.profile-updated` |
| Message JSON | `eventId`, `profileId`, `firstName`, `lastName`, `avatarUrl` |

| Classe | Rôle |
|---|---|
| `config/RabbitConfig` | déclare l'exchange et la conversion en JSON |
| `event/ProfileUpdatedEvent` | le contenu du message |
| `event/ProfileEventPublisher` | envoie le message, après l'enregistrement en base (`AFTER_COMMIT`) |

Lancer RabbitMQ avec Docker (interface web : http://localhost:15672, `guest` / `guest`) :

```bash
docker run -d --name jobboard-rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4.3-management
```

| Cas testé | Résultat |
|---|---|
| Tout est lancé | la carte est mise à jour |
| Student Cards arrêté | le message attend dans la queue ; la carte est mise à jour au redémarrage |
| RabbitMQ arrêté | le profil est enregistré (`200`), mais l'événement est perdu (avertissement dans la console) |

> La queue est créée au premier démarrage de Student Cards : un événement envoyé avant n'est pas conservé.

## Profils, compétences et intérêts

| Table | Contenu |
|---|---|
| `user_profile` | le profil, lié à un compte par `account_id` (unique, identifiant du compte Keycloak) |
| `skill`, `interest` | les catalogues, remplis automatiquement au premier démarrage |
| `profile_skill` | compétence d'un profil, avec `level` (1 à 5) et `years_of_practice` |
| `profile_interest` | intérêts d'un profil |

Exemple : `POST /api/profiles`

```json
{"firstName":"Lina","lastName":"Trabelsi",
"email":"lina@example.com","academicLevel":"4eme annee","learningStyle":"VISUAL","weeklyHours":10}
```

`learningStyle` : `VISUAL`, `AUDITORY`, `READING_WRITING` ou `KINESTHETIC`.

`PUT /api/profiles/1/skills` (la liste envoyée remplace l'ancienne) :

```json
{"skills":[{"skillId":1,"level":4,"yearsOfPractice":2},{"skillId":3,"level":3}]}
```

`PUT /api/profiles/1/interests` :

```json
{"interestIds":[1,3]}
```

Les erreurs sont renvoyées au format `ProblemDetail` par `exception/GlobalExceptionHandler`.

> `accountId` n'est pas envoyé : MS2 le lit dans le token (champ `sub`, l'identifiant du compte Keycloak).
> Personne ne peut donc créer un profil pour un autre compte.

## Sécurité avec Keycloak

```
Client -> Keycloak : nom + mot de passe -> token (JWT)
Client -> MS2 : Authorization: Bearer <token> -> MS2 vérifie la signature, l'émetteur, la date et le rôle
```

Le realm est celui de l'équipe : `7-Scheduling Service/keycloak/jobboard-realm.json`. Lancer Keycloak (depuis ce dossier) :

```bash
docker compose up -d keycloak
```

Console : http://localhost:8180 (`admin` / `admin`), realm `jobboard`, client `jobboard-client`.

| Utilisateur | Mot de passe | Rôle |
|---|---|---|
| `student` | `student` | `STUDENT` |
| `tutor` | `tutor` | `TUTOR` |
| `admin` | `admin` | `ADMIN` |

Obtenir un token : dossier **Keycloak** de la collection Postman (`docs/`), qui l'ajoute ensuite aux autres requêtes.
Dans Swagger : bouton **Authorize**, puis coller le token.

| Fichier | Rôle |
|---|---|
| `config/SecurityConfig` | pages publiques, token obligatoire ailleurs, lecture des rôles (`realm_access.roles`) |
| `@PreAuthorize` dans les contrôleurs | le rôle demandé par chaque endpoint |
| `ProfileService.isOwner` | vérifie que le profil appartient au compte du token |
| `config/OpenApiConfig` | bouton **Authorize** de Swagger |
| `config/FeignAuthConfig` | transmet le token aux autres microservices (OpenFeign) |

> Un microservice qui appelle MS2 doit transmettre le token, comme `FeignAuthConfig`. Sinon MS2 répond `401`.

## Tests

35 tests, sans MySQL, Eureka, RabbitMQ ni Keycloak (base H2 en mémoire). Dans IntelliJ : *Maven → user-service → Lifecycle → test*.

| Classe | Type |
|---|---|
| `service/ProfileServiceTest` | tests unitaires avec Mockito (4) |
| `ProfileApiIntegrationTest` | tests d'intégration avec MockMvc et H2 (13) |
| `SecurityTest` | sans token `401`, mauvais rôle ou mauvais propriétaire `403` (14) |
| `ProfileUpdatedEventTest` | événement `profile.updated`, avec RabbitMQ simulé (4) |

## Docker

Construire l'image (depuis ce dossier, sans installer Maven) :

```bash
docker build -t user-service .
```

Lancer MS2 dans Docker avec sa base MySQL, Eureka, la Gateway et RabbitMQ
(depuis `backend/7-Scheduling Service`, dont le `docker-compose.yml` contient déjà MS2) :

```bash
docker compose up -d --build user-service gateway rabbitmq keycloak
```

Attendre environ 90 secondes (sinon la Gateway répond `503`), puis appeler http://localhost:8089/api/skills avec un token.

> `KEYCLOAK_JWKS` doit être ajouté à `user-service` dans ce `docker-compose.yml`, sinon MS2 ne peut pas vérifier les tokens.

| Variable | Valeur dans Docker |
|---|---|
| `DB_HOST` / `DB_PASSWORD` | `user-db` / `root` |
| `EUREKA_URL` | `http://eureka:8761/eureka` |
| `RABBITMQ_HOST` | `rabbitmq` |
| `KEYCLOAK_JWKS` | `http://keycloak:8180/realms/jobboard/protocol/openid-connect/certs` |

Dans Docker, `localhost` désigne le conteneur lui-même : on utilise donc le nom des services.

## Monitoring : Prometheus et Grafana

```
MS2 (/actuator/prometheus) <- Prometheus lit les métriques toutes les 10 s <- Grafana les affiche
```

Lancer MS2, sa base MySQL, Keycloak, Prometheus et Grafana (depuis ce dossier) :

```bash
docker compose up -d --build
```

| Outil | Lien | Connexion |
|---|---|---|
| Swagger de MS2 | http://localhost:8082/swagger-ui/index.html | |
| Prometheus (la cible `user-service` doit être `UP`) | http://localhost:9090/targets | |
| Grafana, tableau de bord **MS2 - User / Profiling** | http://localhost:3001/d/user-service | `admin` / `admin` |

Le tableau de bord est créé automatiquement : état du service, nombre de requêtes, erreurs `4xx` et `5xx`,
requêtes par seconde, temps de réponse, mémoire Java et connexions MySQL.

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | MS2, MySQL et Keycloak (avec des volumes), Prometheus et Grafana |
| `monitoring/prometheus.yml` | quel service lire, et à quelle fréquence |
| `monitoring/grafana-datasource.yml`, `grafana-dashboards.yml` | branchent Grafana sur Prometheus et chargent le tableau |
| `monitoring/dashboard.json` | le tableau de bord |

> Ne pas lancer ce fichier en même temps que celui de `7-Scheduling Service` : il y aurait deux MS2, avec deux bases différentes.
> Pour la même raison, arrêter MS2 dans IntelliJ avant (port `8082`).
> Mots de passe de démonstration uniquement.

## Structure

```
src/main/java/tn/esprit/jobboard/userservice/
├── UserServiceApplication.java
├── config/       ProfileHealthIndicator, DataInitializer (catalogues), RabbitConfig, SecurityConfig, OpenApiConfig, FeignAuthConfig
├── client/       StudentCardClient, GamificationClient
├── controller/   HelloController, ProfileController, SkillController, InterestController
├── service/      ProfileService, ProgressService, SkillService, InterestService
├── repository/   UserProfileRepository, SkillRepository, InterestRepository
├── entity/       UserProfile, Skill, Interest, ProfileSkill, LearningStyle
├── dto/          requêtes et réponses de l'API
├── mapper/       ProfileMapper (entités <-> DTO)
├── exception/    GlobalExceptionHandler et exceptions (400, 404, 409, 502, 503)
├── event/        ProfileUpdatedEvent, ProfileEventPublisher
```

## Reste à faire

- Interface Next.js.
