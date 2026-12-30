# Plateforme d’apprentissage basée sur des microservices

Une plateforme d’apprentissage construite autour de **7 microservices Spring Boot / Python**, derrière une **API Gateway Spring Cloud**, avec un système de découverte des services (Eureka), une configuration centralisée (Spring Cloud Config), une authentification via **Keycloak** et une communication asynchrone à travers **RabbitMQ**. L’ensemble de l’infrastructure sera exécuté avec **Docker Compose**.

> Chaque microservice possède sa propre base de données (*un bounded context = un microservice = une base de données*). Les services ne partagent jamais leurs tables : ils se référencent uniquement par **identifiant (ID)**, en passant par l’API du service propriétaire (OpenFeign) ou par un événement (RabbitMQ).

---

## Table des matières

- [État d'avancement](#etat-davancement)
- [Architecture](#architecture)
- [Microservices](#microservices)
- [Infrastructure](#infrastructure)
- [Événements asynchrones](#evenements-asynchrones)
- [Stack technologique](#stack-technologique)
- [Démarrage du projet](#demarrage-du-projet)
- [Routes API](#routes-api)
- [Authentification](#authentification)
- [Structure du projet](#structure-du-projet)
- [Diagrammes UML](#diagrammes-uml)

---

## État d'avancement

| Élément | État |
|---------|------|
| Eureka Server (`backend/0-Eureka-Server`) | ✅ Fait |
| API Gateway (`backend/0-API-Gateway`) : routes `lb://`, load balancing, Swagger unifié | ✅ Fait |
| Microservices : client Eureka, Actuator, Swagger, route dans la Gateway | ✅ MS1 (Student Cards) à MS7 |
| Logique métier (entités, endpoints, OpenFeign) | 🟡 En cours selon les services |
| Keycloak, RabbitMQ, Docker Compose (tout le projet), site web Next.js | ✅ Fait |
| Config Server | ⬜ À faire |

---

## Architecture

```text
            ┌─────────────┐   login → JWT   ┌──────────────────┐
 Client ───▶│ Application │ ──────────────▶│ Keycloak :8180   │  (à faire)
 (Angular,  │ Web         │                 └───────┬──────────┘
  React...) └──────┬──────┘                         │ Clés publiques
                   │ Bearer JWT                     ▼
                   ▼
          ┌───────────────────────────────────────────────────────┐
          │       API Gateway (Spring Cloud Gateway) :8089        │
          └──────────────────────┬────────────────────────────────┘
                                 │ lb://nom-du-service (Eureka)
   ┌──────────┬──────────┬───────┼───────┬──────────┬──────────┐
   ▼          ▼          ▼       ▼       ▼          ▼          ▼
  MS1        MS2        MS3     MS4     MS5        MS6        MS7
 Student  User/Prof.  Course/    ML   Gamifi-    Group     Scheduling
  Cards               Group  Clustering cation   Feedback
   │          │          │       │       │          │          │
MariaDB     MySQL      MySQL  MongoDB  H2 →      MySQL      MySQL
                                       MySQL

        MS3 ──CourseCompleted──▶ RabbitMQ ──▶ MS5     (à faire)
        MS7 ──SessionScheduled─▶ RabbitMQ ──▶ MS6     (à faire)

 Eureka :8761 (registre des services)
 Config Server :8888 ◀── config-repo (Git)            (à faire)
```

Toutes les requêtes du client passent par l'API Gateway. Une fois Keycloak en place, elles contiendront un **Bearer JWT**.

---

## Microservices

| # | Service | Dossier | Responsabilité | Base de données | Port | Nom Eureka | Route Gateway |
|---|---------|---------|----------------|-----------------|------|------------|---------------|
| MS1 | **Student Cards** | `1-Student-Cards` | Carte pour chaque étudiant et enseignant (design selon le programme ; plus tard QR code et Apple Wallet) | MariaDB (`student_card_db`) | `8081` | `student-card-service` | `/api/cards/**` |
| MS2 | **User / Profiling** | `2-User-Profiling` | Profils, intérêts, compétences et préférences d'apprentissage | MySQL (`user_db`) | `8082` | `user-service` | `/api/users/**`, `/api/profiles/**` |
| MS3 | **Course / Group** | `3-Course-Group` | Cours, inscriptions, groupes d'étude et membres | MySQL (`course_db`) | `8083` | `course-group-service` | `/api/courses/**` |
| MS4 | **ML Clustering Engine** | `4-ML Clustering Engine` | Regroupement des apprenants en clusters à partir de leurs profils | MongoDB (`clustering_db`) | `8084` | `ml-clustering-service` | `/api/clustering/**` |
| MS5 | **Gamification Engine** | `5-Gamification Engine` | Points, niveaux, badges et avatars | H2 en mémoire pour l'instant (`gamification_db`) | `8085` | `gamification-service` | `/api/gamification/**` |
| MS6 | **Group Feedback** | `6-Group Feedback Service` | Sondages anonymes, état de santé des groupes et suivi des groupes en difficulté | MySQL (`feedback_db`, prévu) | `8086` | `group-feedback-service` | `/api/feedback/**` |
| MS7 | **Scheduling** | `7-Scheduling Service` | Sessions, participants et disponibilités | MySQL (`scheduling_db`, prévu) | `8087` | `scheduling-service` | `/api/scheduling/**` |

> Le dossier `1-Auth` contient l'ancien squelette du service d'authentification (`auth-service`, PostgreSQL `auth_db`).
> Il n'est pas encore enregistré dans Eureka ni routé par la Gateway.

Chaque service a son propre `README.md` (lancement, liens utiles, Eureka, atelier API Gateway).

---

## Infrastructure

| Composant | Rôle | Port | État |
|-----------|------|------|------|
| **API Gateway** (Spring Cloud Gateway) | Point d'entrée unique, routage (`lb://nom-du-service`), load balancing, Swagger unifié | `8089` | ✅ |
| **Eureka Server** | Registre des services (enregistrement et heartbeat toutes les 30 secondes) | `8761` | ✅ |
| **Keycloak** | Fournisseur d'identité, utilise le realm `jobboard` et délivre les JWT | `8180` | ⬜ |
| **Config Server** (Spring Cloud Config) | Gestion centralisée des configurations, chargées au démarrage de chaque service | `8888` | ⬜ |
| **config-repo** (GitHub) | Dépôt Git contenant les fichiers de configuration | — | ⬜ |
| **RabbitMQ** | Broker de messages, avec un topic exchange nommé `platform.events` | `5672` (interface Web : `15672`) | ⬜ |

Avec Docker Compose, tous les services métier fonctionneront sur un même réseau : `jobboard-net`.

---

## Événements asynchrones

L'échange de messages sera assuré par un topic exchange nommé **`platform.events`** (pas encore implémenté).

| Événement | Émetteur (Publisher) | Routing Key | Consommateur (Consumer) | Effet |
|-----------|---------------------|-------------|--------------------------|-------|
| `CourseCompleted` | MS3 Course / Group | `course.completed` | MS5 Gamification | Attribue des points et des badges |
| `SessionScheduled` | MS7 Scheduling | `session.scheduled` | MS6 Group Feedback | À définir par MS6 |

Les consommateurs seront **idempotents** : chaque événement contient un `eventId` (UUID). Si un même événement est reçu plusieurs fois, il est traité une seule fois.

---

## Stack technologique

- **Backend :** Java 17, Spring Boot (3.3 à 4.1 selon les services), Spring Cloud (Gateway, Netflix Eureka, Config, OpenFeign, LoadBalancer), Spring Data JPA / MongoDB, Spring AMQP.
- **Documentation API :** springdoc-openapi (Swagger UI), portail unifié dans la Gateway.
- **Machine Learning :** Python (moteur de clustering).
- **Sécurité :** Keycloak, OAuth2 / JWT.
- **Messagerie :** RabbitMQ.
- **Bases de données :** MySQL / MariaDB (XAMPP en local), PostgreSQL, MongoDB, H2.
- **Frontend :** application Web Next.js (React, TypeScript, Tailwind CSS), dossier `frontend/`.
- **DevOps :** Docker, Docker Compose, Git / GitHub, Postman.

---

## Démarrage du projet

### Prérequis

- JDK 17+ (Maven n'est pas nécessaire : chaque service a un Maven Wrapper, ou utilise celui de `backend/0-Eureka-Server`).
- MySQL / MariaDB (XAMPP, port `3306`, utilisateur `root` sans mot de passe).
- MongoDB pour MS4, Python 3.10+ pour le moteur ML.
- Node.js pour l'application Web.

### Lancer en local (sans Docker)

Ordre de démarrage :

1. **MySQL / MariaDB** (XAMPP).
2. **Eureka Server** : depuis `backend/0-Eureka-Server`, `.\mvnw.cmd spring-boot:run` → http://localhost:8761.
3. **Microservices** : depuis IntelliJ (bouton ▶), ou depuis `backend/0-Eureka-Server` :
   `.\mvnw.cmd -f "..\<dossier-du-service>\pom.xml" spring-boot:run`.
4. **API Gateway** : depuis `backend/0-API-Gateway`, `.\mvnw.cmd spring-boot:run "-Dmaven.test.skip=true"`.
5. **Application Web** : depuis `frontend`, `npm install` puis `npm run dev` → http://localhost:4000.

> Pour arrêter MySQL, utilisez le bouton **Stop** de XAMPP : un arrêt brutal (fermeture du PC ou de XAMPP sans Stop)
> peut corrompre les tables système de MariaDB et l'empêcher de redémarrer.

### Lancer avec Docker Compose

Une seule commande, à la racine du projet. Rien à compiler avant ; le premier lancement est long (téléchargement des librairies).
Arrêter d'abord les services lancés depuis IntelliJ : ils utilisent les mêmes ports.

```bash
docker compose up -d --build     # construire et démarrer toute l'infrastructure
docker compose logs -f           # consulter les logs
docker compose down              # arrêter les conteneurs
docker compose down -v           # arrêter et supprimer les volumes (bases de données)
docker compose --profile demo run --rm demo-data   # ajouter des données de démonstration (6 étudiants, 2 cours)
```

Site web : http://localhost:4000. Comptes : `tutor`, `student`, `admin` (mot de passe = nom d'utilisateur), et `amira`, `yassine`,
`ines`, `karim`, `salma` avec les données de démonstration.

### URLs utiles

| Composant | URL |
|-----------|-----|
| **Site web** | [http://localhost:4000](http://localhost:4000) |
| API Gateway | [http://localhost:8089](http://localhost:8089) |
| **Swagger unifié** (tous les services) | [http://localhost:8089/swagger-ui.html](http://localhost:8089/swagger-ui.html) |
| Tableau de bord Eureka | [http://localhost:8761](http://localhost:8761) |
| Config Server | [http://localhost:8888](http://localhost:8888) |
| Console d'administration Keycloak | [http://localhost:8180](http://localhost:8180) |
| Interface de gestion RabbitMQ | [http://localhost:15672](http://localhost:15672) |

---

## Routes API

Toutes les requêtes passent par l'API Gateway : `http://localhost:8089`.

| Route | Microservice | Documentation OpenAPI via la Gateway |
|-------|--------------|--------------------------------------|
| `/api/cards/**` | MS1 · Student Cards | `/cards/v3/api-docs` |
| `/api/users/**`, `/api/profiles/**` | MS2 · User / Profiling | `/users/v3/api-docs` |
| `/api/courses/**` | MS3 · Course / Group | `/course-group/v3/api-docs` |
| `/api/clustering/**` | MS4 · ML Clustering Engine | `/clustering/v3/api-docs` |
| `/api/gamification/**` | MS5 · Gamification Engine | `/gamification/v3/api-docs` |
| `/api/feedback/**` | MS6 · Group Feedback | `/feedback/v3/api-docs` |
| `/api/scheduling/**` | MS7 · Scheduling | `/scheduling/v3/api-docs` |

Load balancing : **Round Robin** par défaut ; **Random** pour `gamification-service`, `group-feedback-service` et `user-service`.
Pour ajouter une route, voir `backend/0-API-Gateway/README.md`.

---

## Authentification

À mettre en place :

1. Le client se connecte via **Keycloak** (realm `jobboard`) et reçoit un **JWT**.
2. Chaque requête envoyée à l'API Gateway contient le header `Authorization: Bearer <token>`.
3. L'API Gateway valide le token à l'aide des clés publiques de Keycloak avant de transmettre la requête au microservice concerné.

Les rôles prévus sont :

- `STUDENT` : Étudiant.
- `TUTOR` : Tuteur.
- `ADMIN` : Administrateur.

---

## Structure du projet

```text
.
├── backend/
│   ├── 0-API-Gateway/              # API Gateway (Spring Cloud Gateway)
│   ├── 0-Eureka-Server/            # Registre des services
│   ├── 1-Auth/                     # ancien squelette auth-service
│   ├── 1-Student-Cards/            # MS1
│   ├── 2-User-Profiling/           # MS2
│   ├── 3-Course-Group/             # MS3
│   ├── 4-ML Clustering Engine/     # MS4
│   ├── 5-Gamification Engine/      # MS5
│   ├── 6-Group Feedback Service/   # MS6
│   └── 7-Scheduling Service/       # MS7
├── documentation/
│   ├── diagrams/                   # architecture, diagrammes de classes (PNG + microservices.drawio)
│   └── presentation/               # document technique, présentation, images
├── frontend/                       # site web Next.js (tous les services)
└── README.md
```

---

## Diagrammes UML

Les diagrammes sont disponibles dans le dossier [`documentation/diagrams/`](documentation/diagrams/) et peuvent être ouverts avec [draw.io](https://app.diagrams.net) (`microservices.drawio`).

Ils comprennent :

- **Diagramme d'architecture des microservices :** présentation de l'API Gateway, des microservices, des bases de données, de RabbitMQ, d'Eureka, de Config Server et de Keycloak.
- **Diagramme de classes global du domaine :** représentation conceptuelle de l'ensemble du modèle métier de la plateforme, avec des couleurs différentes selon le microservice propriétaire.
- **Diagrammes de classes par domaine :** représentation des classes de chaque microservice, des identifiants partagés entre services (OpenFeign) et des événements échangés via RabbitMQ.
