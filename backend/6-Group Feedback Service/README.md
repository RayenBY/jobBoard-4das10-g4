# Group Feedback Service (MS6)

Sondages anonymes sur le fonctionnement des groupes pendant le projet, etat de sante de chaque groupe
(sain, a surveiller, en difficulte) et suivi des groupes en difficulte par l'enseignant.
Port `8086` — route Gateway prevue : `/api/feedback/**`.

Responsable : Sarra Souidi — Equipe SKILLOM

Ce service est un **client Eureka** : il s'enregistre au demarrage dans le serveur de decouverte
(voir le dossier `backend/0-Eureka-Server`) sous le nom `GROUP-FEEDBACK-SERVICE`, et expose sa sante via **Spring Boot Actuator**.

## Liens utiles (service lance en local)

| Quoi | Lien |
|------|------|
| Test du service | http://localhost:8086/api/feedback/hello |
| Page d'accueil | http://localhost:8086 |
| **Dashboard Eureka** (le service doit apparaitre `UP`) | http://localhost:8761 |
| **Sante du service** (Actuator) | http://localhost:8086/actuator/health |
| Informations du service (Actuator) | http://localhost:8086/actuator/info |
| Metriques (Actuator) | http://localhost:8086/actuator/metrics |
| Requetes HTTP traitees (Actuator) | http://localhost:8086/actuator/metrics/http.server.requests |
| Niveaux de logs (Actuator) | http://localhost:8086/actuator/loggers |
| 2e instance (port 8096) : test | http://localhost:8096/api/feedback/hello |
| 2e instance (port 8096) : sante | http://localhost:8096/actuator/health |

## Lancer en local

Ordre important : **1) le serveur Eureka, 2) RabbitMQ, 3) le service**.

1. Lancer le serveur Eureka (voir `backend/0-Eureka-Server/README.md`), disponible sur http://localhost:8761.
2. Lancer RabbitMQ (voir l'atelier RabbitMQ), disponible sur http://localhost:15672 (guest / guest).
3. Lancer le service, depuis le dossier `backend/0-Eureka-Server` (on utilise son Maven Wrapper) :

```bash
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
.\mvnw.cmd -f "..\6-Group Feedback Service\pom.xml" spring-boot:run
```

> Si Eureka n'est pas lance, le service demarre quand meme mais affiche des erreurs de connexion
> a `localhost:8761` dans la console, et n'apparait pas dans le dashboard.
> Si RabbitMQ n'est pas lance, le service demarre mais le message de fin de sondage n'est pas publie (il est seulement journalise).

**Eureka sur un autre PC** : definir `EUREKA_URL` avant le lancement, sans modifier aucun fichier :

```bash
$env:EUREKA_URL="http://ADRESSE-IP:8761/eureka"
```
## Docker

Le `Dockerfile` est a la racine du service (image `eclipse-temurin:17-jdk`, port 8086).

Generer le jar (depuis `backend/0-Eureka-Server`) :

```bash
.\mvnw.cmd -f "..\6-Group Feedback Service\pom.xml" clean package -DskipTests
```

Construire et lancer l'image (depuis le dossier du service) :

```bash
docker build -t feedback-service .
docker run -d -p 8086:8086 --name feedbackContainer -e EUREKA_URL=http://host.docker.internal:8761/eureka -e MYSQL_HOST=host.docker.internal -e RABBITMQ_HOST=host.docker.internal -e EUREKA_INSTANCE_PREFERIPADDRESS=false -e EUREKA_INSTANCE_HOSTNAME=localhost feedback-service
```

Dans un conteneur, `localhost` ne designe pas la machine hote : les adresses d'Eureka, de MySQL et de RabbitMQ passent donc par `host.docker.internal`.
Test valide : `/api/feedback/hello` repond et le service est `UP` dans Eureka.
## Endpoints

### Sondages (`/api/feedback/surveys`)

| Methode | URL | Description |
|---------|-----|-------------|
| GET | `/api/feedback/surveys` | Liste des sondages |
| GET | `/api/feedback/surveys/{id}` | Un sondage |
| POST | `/api/feedback/surveys` | Creer un sondage (201) |
| PUT | `/api/feedback/surveys/{id}` | Modifier un sondage ; `active=false` le clot et publie `feedback.survey.completed` |
| DELETE | `/api/feedback/surveys/{id}` | Supprimer un sondage (204) |

### Reponses anonymes (`/api/feedback/surveys/{surveyId}/responses`)

| Methode | URL | Description |
|---------|-----|-------------|
| POST | `/api/feedback/surveys/{surveyId}/responses` | Repondre au sondage (201) ; refuse si le sondage est clos (409) |
| GET | `/api/feedback/surveys/{surveyId}/responses` | Toutes les reponses du sondage |
| GET | `/api/feedback/surveys/{surveyId}/responses/{responseId}` | Une reponse |
| PUT | `/api/feedback/surveys/{surveyId}/responses/{responseId}` | Moderer une reponse (score et commentaire) |
| DELETE | `/api/feedback/surveys/{surveyId}/responses/{responseId}` | Supprimer une reponse (204) |
| GET | `/api/feedback/surveys/{surveyId}/stats` | Nombre de reponses et moyenne des scores |

### Suivi des groupes (`/api/feedback/groups`)

| Methode | URL | Description |
|---------|-----|-------------|
| GET | `/api/feedback/groups` | Liste des groupes suivis |
| GET | `/api/feedback/groups/{id}` | Un groupe suivi |
| POST | `/api/feedback/groups` | Creer un suivi (201) ; 409 si le groupe existe deja |
| PUT | `/api/feedback/groups/{id}` | Modifier l'etat (`SAIN`, `A_SURVEILLER`, `EN_DIFFICULTE`) et la note |
| DELETE | `/api/feedback/groups/{id}` | Supprimer un suivi (204) |

### Communication synchrone et test

| Methode | URL | Description |
|---------|-----|-------------|
| GET | `/api/feedback/hello` | Test du service |
| GET | `/api/feedback/gamification/hello` | Appel de MS5 par son nom Eureka |
| GET | `/api/feedback/gamification/{studentId}` | Profil de gamification d'un etudiant (404 si absent, 503 si MS5 est arrete) |

## Enregistrement dans Eureka (ce qui a ete fait)

Le service est un **client Eureka** : il s'enregistre sous son nom logique
(`spring.application.name=group-feedback-service`, affiche `GROUP-FEEDBACK-SERVICE` dans Eureka),
envoie un heartbeat toutes les 30 secondes, et les autres services peuvent le retrouver par ce nom,
sans adresse IP ecrite en dur.

### 1. `pom.xml`

- Propriete `spring-cloud.version` = `2023.0.3` (version de Spring Cloud compatible avec Spring Boot 3.3.x).
- Dependances : `spring-cloud-starter-netflix-eureka-client`, `spring-boot-starter-actuator`, `spring-boot-starter-amqp`.
- Bloc `dependencyManagement` important le BOM `spring-cloud-dependencies`.

### 2. Classe principale

Annotation `@EnableDiscoveryClient` sur `GroupFeedbackServiceApplication` : elle rend explicite le role de client Eureka.

### 3. `application.properties`

```properties
# Eureka (adresse configurable par la variable EUREKA_URL, localhost par defaut)
eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
eureka.instance.prefer-ip-address=true
eureka.client.healthcheck.enabled=true

# Actuator
management.endpoints.web.exposure.include=health,info,metrics,loggers
management.endpoint.health.show-details=always
management.info.env.enabled=true

# Informations publiees dans /actuator/info
info.app.name=Group Feedback
info.app.version=1.0.0
info.app.description=Microservice de sondages anonymes et de suivi des groupes
info.app.team=Equipe SKILLOM
```

- `eureka.client.healthcheck.enabled=true` : Eureka recoit le statut reel calcule par `/actuator/health`.
- `management.endpoint.health.show-details=always` : `/actuator/health` affiche le detail des composants.
- `management.info.env.enabled=true` : publie les proprietes `info.*` dans `/actuator/info`.

### 4. Lancer une 2e instance (montee en charge)

Depuis `backend/0-Eureka-Server` :

```bash
.\mvnw.cmd -f "..\6-Group Feedback Service\pom.xml" spring-boot:run "-Dspring-boot.run.arguments=--server.port=8096"
```

Resultat attendu dans le dashboard : `GROUP-FEEDBACK-SERVICE` avec **2 instances** (ports 8086 et 8096), toutes deux `UP`.

### 5. Verification

1. Lancer Eureka puis le service, attendre environ 30 secondes, **recharger** http://localhost:8761
   (la page ne se rafraichit pas toute seule) : `GROUP-FEEDBACK-SERVICE` apparait avec le statut **UP**.
2. Ouvrir http://localhost:8086/actuator/health : `"status":"UP"`.
3. Ouvrir http://localhost:8086/actuator/info : nom, version, description et equipe du service.

![Dashboard Eureka](docs/eureka-dashboard.png)

## Communication synchrone (OpenFeign)

MS6 appelle **MS5 Gamification** par son nom Eureka, sans adresse en dur :
- `GET /api/feedback/gamification/hello` : appel `GET /api/gamification/hello` de MS5.
- `GET /api/feedback/gamification/{studentId}` : profil de gamification d'un etudiant.

Si MS5 est arrete : **503**. Si le profil est absent : **404**.

Tests valides : hello (200), etudiant inconnu (404), MS5 arrete (503).

## Communication asynchrone (RabbitMQ)

| Sens | Evenement | Exchange | Routing key | Partenaire |
|---|---|---|---|---|
| Publie | `feedback.survey.completed` | `platform.events` | `feedback.survey.completed` | MS5 Gamification |
| Publie (prevu) | `feedback.group.health` | `platform.events` | `feedback.group.health` | MS4 ML Clustering |
| Consomme (prevu) | `session.scheduled` | `platform.events` | `session.scheduled` | MS7 Scheduling |
| Consomme (prevu) | `account.deleted` | `platform.events` | `account.deleted` | MS1 Auth |

Quand un sondage passe de actif a clos, MS6 publie un message JSON contenant `eventId`, `surveyId`,
`groupName`, `responseCount` et `averageScore`. Le message ne contient **aucun identifiant d'etudiant**.
Les points de gamification sont donc attribues au groupe, pas a une personne.

Test : une file `test-feedback-survey` liee a `platform.events` avec la routing key `feedback.survey.completed`
permet de verifier le message dans l'interface RabbitMQ (http://localhost:15672).
Test valide : fermer un sondage (`active=false`) affiche `publie` dans la console de MS6 et la file passe a 1 message.

## Observabilite avec Actuator

- **HealthIndicator personnalise** : la classe `FeedbackHealthIndicator` ajoute un composant `feedback`
  dans `/actuator/health`. Plus tard, elle pourra verifier la base `feedback_db` et renvoyer `DOWN`.
- **`/actuator/info`** renvoie :

```json
{"app":{"name":"Group Feedback","version":"1.0.0",
  "description":"Microservice de sondages anonymes et de suivi des groupes","team":"Equipe SKILLOM"}}
```

- **`/actuator/metrics/http.server.requests`** : apres plusieurs appels a `/api/feedback/hello`, la mesure `COUNT`
  donne le nombre de requetes traitees et `MAX` la duree de la plus lente.
  `?tag=status:200` ne compte que les requetes reussies.

## Reste a faire

- Consommateur `feedback.survey.completed` dans MS5 (Yessmine).
- Securite Keycloak : validation du jeton JWT, 401 sans jeton, 403 avec un mauvais role.
- Documentation Swagger avec le schema bearer.
- Docker Compose commun a l'equipe (MS6 y sera ajoute).
- Publication de `feedback.group.health` vers MS4 et MS3.
- Consommation de `session.scheduled` (MS7) et `account.deleted` (MS1).
- Appels REST vers MS3 Course/Group et MS2 Profiling (OpenFeign).

## Atelier API Gateway

Le service est accessible via la **Gateway commune** (`backend/0-API-Gateway`).
Port 8080 par defaut ; en local, si 8080 est occupe : `$env:SERVER_PORT="8888"` avant de lancer la Gateway.

Lancement de la Gateway (depuis `backend/0-API-Gateway`) :

```bash
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
$env:SERVER_PORT="8888"
.\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"
```

### Partie 2 - Routes statiques
- **Methode 1 (Java)** : `RouteLocator` qui envoie `/api/feedback/**` vers `http://localhost:8086`.
- **Methode 2 (properties)** : la meme route ecrite dans `application.properties`.
- Limite : l'adresse est ecrite en dur ; si le service change de port ou a plusieurs instances, la route ne suit pas.

### Partie 3 - Route dynamique et load balancing
Lignes ajoutees dans `0-API-Gateway/src/main/resources/application.properties` (routes 2 et 3) :

    spring.cloud.gateway.server.webflux.routes[2].id=GROUP-FEEDBACK
    spring.cloud.gateway.server.webflux.routes[2].uri=lb://group-feedback-service
    spring.cloud.gateway.server.webflux.routes[2].predicates[0]=Path=/api/feedback/**

`lb://group-feedback-service` : la Gateway demande a **Eureka** ou se trouvent les instances du service,
puis repartit les requetes entre elles. Deux instances sont lancees : **8086** et **8096**.

| Statique (`http://localhost:8086`) | Dynamique (`lb://group-feedback-service`) |
|---|---|
| adresse fixe ecrite en dur | nom du service, resolu par Eureka |
| une seule instance | plusieurs instances, load balancing |
| a modifier si le port change | s'adapte automatiquement |

![Requete vers 8086](docs/p3-lb-8086.png)
*Via la Gateway : la requete est traitee par l'instance 8086.*

![Requete vers 8096](docs/p3-lb-8096.png)
*Requete suivante : traitee par l'instance 8096.*

#### Q2.b - Algorithme de load balancing par defaut
![Logs Round Robin](docs/p3-logs-roundrobin.png)
*Logs TRACE de la Gateway (`ReactiveLoadBalancerClientFilter`) : 8096, 8086, 8096, 8086...*

**Reponse :** les requetes alternent strictement entre les deux instances.
L'algorithme par defaut de **Spring Cloud LoadBalancer** est donc le **Round Robin**
(classe `RoundRobinLoadBalancer`) : chaque instance recoit la meme part des requetes.

#### Q3 - Algorithme Random pour Group Feedback
Nouvelle classe `0-API-Gateway/src/main/java/com/esprit/gateway/GroupFeedbackLoadBalancerConfig.java` :

    @Configuration
    @LoadBalancerClient(name = "group-feedback-service", configuration = RandomLoadBalancerConfig.class)
    public class GroupFeedbackLoadBalancerConfig { }

- `@LoadBalancerClient(name = ...)` applique la configuration **seulement** au service nomme ;
  les autres microservices gardent leur algorithme.
- `RandomLoadBalancerConfig` (deja present dans la Gateway) declare un `RandomLoadBalancer`
  qui choisit une instance **au hasard**.

![Logs Random](docs/p3-logs-random.png)
*Apres configuration Random : 8086, 8086, 8096, 8086, 8086, 8086 (ordre irregulier).*

| | Round Robin (defaut) | Random |
|---|---|---|
| Choix de l'instance | a tour de role | au hasard |
| Ordre observe | 8096, 8086, 8096, 8086... | 8086, 8086, 8096, 8086... |
| Repartition | parfaitement egale | egale en moyenne seulement |

### Partie 4 - Documentation Swagger et tests Postman
Dependance ajoutee au service : `springdoc-openapi-starter-webmvc-ui` (2.6.0),
avec les annotations `@Tag` et `@Operation` dans `HelloController`.

Dans la Gateway : route `GROUP-FEEDBACK-DOCS` (`/feedback/v3/api-docs` reecrit en `/v3/api-docs`)
et entree `springdoc.swagger-ui.urls[1]` = **Group Feedback** dans le portail unifie.

| Quoi | Lien |
|---|---|
| Swagger du service | http://localhost:8086/swagger-ui.html |
| Doc OpenAPI via la Gateway | http://localhost:8888/feedback/v3/api-docs |
| Swagger unifie (Gateway) | http://localhost:8888/swagger-ui.html, puis choisir **Group Feedback** |

![Swagger du service](docs/swagger.png)
*Swagger de Group Feedback Service (port 8086).*

![Swagger unifie](docs/swagger-unifie-gateway.png)
*Portail Swagger unifie de la Gateway : Gamification et Group Feedback ; Execute renvoie 200.*

**Postman :** collection `docs/GroupFeedback-ApiGateway.postman_collection.json`
(variable `gateway` = `http://localhost:8888`, a mettre sur 8080 si besoin).

| Requete | URL |
|---|---|
| Hello via Gateway | `{{gateway}}/api/feedback/hello` |
| Documentation OpenAPI via Gateway | `{{gateway}}/feedback/v3/api-docs` |
| Hello direct (sans Gateway) | `http://localhost:8086/api/feedback/hello` |

![Postman](docs/p4-postman.png)
*Postman : GET via la Gateway, 200 OK, reponse de l'instance 8096.*


## Observabilite : Prometheus et Grafana

- Dependance `micrometer-registry-prometheus` dans le `pom.xml`.
- `management.endpoints.web.exposure.include=health,info,metrics,loggers,prometheus` dans `application.properties`.
- Metriques brutes : http://localhost:8086/actuator/prometheus

Fichier `monitoring/prometheus.yml` :

    global:
      scrape_interval: 15s
    scrape_configs:
      - job_name: 'group-feedback-service'
        metrics_path: '/actuator/prometheus'
        static_configs:
          - targets: ['host.docker.internal:8086']

Lancement (depuis le dossier du service) :

    docker run -d --name prometheus -p 9090:9090 -v "C:\projets\jobBoard-4das10-g4\backend\6-Group Feedback Service\monitoring\prometheus.yml:/etc/prometheus/prometheus.yml" prom/prometheus
    docker run -d --name grafana -p 3000:3000 grafana/grafana

- Prometheus : http://localhost:9090/targets, la cible `group-feedback-service` doit etre `UP`.
- Grafana : http://localhost:3000 (admin / admin). Source de donnees Prometheus avec l'URL `http://host.docker.internal:9090`.
- Requete du dashboard : `rate(http_server_requests_seconds_count{job="group-feedback-service"}[5m])`.

## Load balancing : test de repartition

Deux instances de MS6 sont lancees : 8086 (Docker) et 8096 (Maven). La Gateway route `/api/feedback/**` vers `lb://group-feedback-service`.

Mesure avec `/actuator/metrics/http.server.requests` (COUNT), avant et apres 6 appels a `http://localhost:8089/api/feedback/gamification/hello` :

| Instance | Avant | Apres | Difference |
|---|---|---|---|
| 8086 | 156 | 163 | +7 |
| 8096 | 7 | 11 | +4 |

Les deux compteurs augmentent : la Gateway repartit les requetes entre les instances. Les ecarts ne sont pas exacts car les lectures des compteurs et les interrogations de Prometheus sont aussi comptees.