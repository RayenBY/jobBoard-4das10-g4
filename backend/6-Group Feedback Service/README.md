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
| Test du service | http://localhost:8086/hello |
| Page d'accueil | http://localhost:8086 |
| **Dashboard Eureka** (le service doit apparaitre `UP`) | http://localhost:8761 |
| **Sante du service** (Actuator) | http://localhost:8086/actuator/health |
| Informations du service (Actuator) | http://localhost:8086/actuator/info |
| Metriques (Actuator) | http://localhost:8086/actuator/metrics |
| Requetes HTTP traitees (Actuator) | http://localhost:8086/actuator/metrics/http.server.requests |
| Niveaux de logs (Actuator) | http://localhost:8086/actuator/loggers |
| 2e instance (port 8096) : test | http://localhost:8096/hello |
| 2e instance (port 8096) : sante | http://localhost:8096/actuator/health |

## Lancer en local

Ordre important : **1) le serveur Eureka, 2) le service**.

1. Lancer le serveur Eureka (voir `backend/0-Eureka-Server/README.md`), disponible sur http://localhost:8761.
2. Lancer le service, depuis le dossier `backend/0-Eureka-Server` (on utilise son Maven Wrapper) :

```bash
$env:JAVA_HOME="C:\Program Files\Java\jdk-17"
.\mvnw.cmd -f "..\6-Group Feedback Service\pom.xml" spring-boot:run
```

> Si Eureka n'est pas lance, le service demarre quand meme mais affiche des erreurs de connexion
> a `localhost:8761` dans la console, et n'apparait pas dans le dashboard.

**Eureka sur un autre PC** : definir `EUREKA_URL` avant le lancement, sans modifier aucun fichier :

```bash
$env:EUREKA_URL="http://ADRESSE-IP:8761/eureka"
```

## Endpoints

| Methode | URL | Description |
|---------|-----|-------------|
| GET | `/hello` | Test : renvoie "Hello, je suis le microservice 6 : Group Feedback" |

## Enregistrement dans Eureka (ce qui a ete fait)

Le service est un **client Eureka** : il s'enregistre sous son nom logique
(`spring.application.name=group-feedback-service`, affiche `GROUP-FEEDBACK-SERVICE` dans Eureka),
envoie un heartbeat toutes les 30 secondes, et les autres services peuvent le retrouver par ce nom,
sans adresse IP ecrite en dur.

### 1. `pom.xml`

- Propriete `spring-cloud.version` = `2023.0.3` (version de Spring Cloud compatible avec Spring Boot 3.3.x).
- Dependances : `spring-cloud-starter-netflix-eureka-client` et `spring-boot-starter-actuator`.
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

## Observabilite avec Actuator

- **HealthIndicator personnalise** : la classe `FeedbackHealthIndicator` ajoute un composant `feedback`
  dans `/actuator/health`. Plus tard, elle pourra verifier la base `feedback_db` et renvoyer `DOWN`.
- **`/actuator/info`** renvoie :

```json
{"app":{"name":"Group Feedback","version":"1.0.0",
"description":"Microservice de sondages anonymes et de suivi des groupes","team":"Equipe SKILLOM"}}
```

- **`/actuator/metrics/http.server.requests`** : apres plusieurs appels a `/hello`, la mesure `COUNT`
  donne le nombre de requetes traitees et `MAX` la duree de la plus lente.
  `?tag=status:200` ne compte que les requetes reussies.

## Reste a faire

- Sondages, reponses anonymes, etat de sante des groupes et suivis (base MySQL `feedback_db`).
- Appels REST vers MS3 Course/Group et MS2 Profiling (OpenFeign).
- RabbitMQ : consommer `session.scheduled` (MS7) et `account.deleted` (MS1),
  publier `feedback.survey.completed` (MS5) et `feedback.group.health` (MS4).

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

