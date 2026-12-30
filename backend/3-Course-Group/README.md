# MS3 — Course / Group Service

Microservice Spring Boot qui gère les cours, les groupes d’étude, les membres et les inscriptions.

## Stack et lancement

- Java 17, Spring Boot 3.4.5, Spring Cloud 2024.0.2.
- Spring MVC, Spring Data JPA, MySQL, OpenFeign, Eureka, OAuth2 Resource Server et Spring AMQP.
- Démarrage local depuis ce dossier : `mvn spring-boot:run`.
- Tests : `mvn clean test`.

La configuration locale se trouve dans `src/main/resources/application.properties`. En Docker, fournir les variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` et, si nécessaire, `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI`. Aucun secret ne doit être commité.

## Endpoints MS3 actuellement implémentés

| Méthode | URI | Fonction |
|---|---|---|
| `POST` | `/api/courses` | Créer un cours |
| `GET` | `/api/courses` | Lister les cours |
| `GET` | `/api/courses/{id}` | Lire un cours |
| `PUT` | `/api/courses/{id}` | Modifier un cours |
| `DELETE` | `/api/courses/{id}` | Supprimer un cours |
| `GET` | `/api/courses/{id}/groups` | Lister les groupes d’un cours |
| `GET` | `/api/courses/{id}/enrollments` | Lister les inscriptions : toutes pour le tuteur du cours ou un admin, seulement la sienne pour un étudiant |
| `POST` | `/api/courses/{id}/enrollments` | Inscrire un étudiant après vérification MS2 |
| `GET` | `/api/groups/{id}` | Lire un groupe |
| `PUT` | `/api/groups/{id}/members` | Ajouter/retirer les membres explicitement indiqués |
| `POST` | `/api/enrollments/{id}/complete` | Compléter une inscription et enregistrer l’événement outbox |
| `POST` | `/api/groups/{id}/publish` | Publier un groupe : envoie `group.published` à MS7 |
| `POST` | `/api/courses/{id}/group-generation-requests` | Demander une génération de groupes à MS4 |
| `GET` | `/api/group-generation-requests/{id}` | Suivre la génération |
| `GET` | `/api/group-generation-requests/{id}/assignments` | Lire la proposition de MS4 |
| `POST` | `/api/group-generation-requests/{id}/groups` | Accepter la proposition : crée les groupes et leurs membres |

Il n’existe actuellement ni création manuelle d’un groupe, ni liste des inscriptions.

Les controllers délèguent aux services métier, qui utilisent les repositories JPA. L’API est stateless et protégée par JWT Keycloak. Les lectures API demandent un rôle SKILLOOM reconnu; les écritures de cours, la gestion des membres et la complétion exigent TUTOR ou ADMIN.

Règles d’accès :

- un STUDENT ne peut inscrire que lui-même (`403` sinon); un TUTOR ou un ADMIN peut inscrire tout étudiant;
- un TUTOR ne gère que les cours qu’il a créés : modification, suppression, membres, génération, publication et complétion (`403` sinon); un ADMIN gère tous les cours (la génération reste réservée au TUTOR);
- le propriétaire est le `sub` du token, enregistré à la création (`owner_account_id`). `tutorId` reste une simple information. Les cours créés avant cette règle n’ont pas de propriétaire et restent ouverts à tous les tuteurs.

Erreurs : cours sans titre `400`; suppression d’un cours encore utilisé `409`; groupe plein `409`.

Swagger/OpenAPI décrit les endpoints et le schéma Bearer JWT. La documentation est publique, comme dans les autres services, pour s’afficher dans le Swagger de la Gateway; l’API demande toujours un token. `MS3_SWAGGER_PUBLIC=false` la rend privée.

## MS3 → MS2 : vérification de profils via OpenFeign

`Ms2HelloClient` utilise Eureka sous le nom `user-service` et appelle :

- `GET /api/profiles/{id}` pour vérifier un profil;
- `GET /api/profiles/me` pour connaître l’ID numérique de l’étudiant connecté;
- `GET /api/users/hello` pour le endpoint de communication de test.

`FeignAuthConfig` transmet le JWT courant dans l’en-tête `Authorization: Bearer ...`. Les timeouts configurés pour `user-service` sont de 2 s à la connexion et 5 s à la lecture. MS3 conserve les erreurs HTTP client de MS2 (`400`, `401`, `403`, `404`, etc.); les erreurs serveur ou de transport deviennent `503`.

**Identité :** MS3 stocke des identifiants numériques (`studentId`, `userId`). MS2 fait le lien : `accountId` est le `sub` du token, et `GET /api/profiles/me` renvoie le profil de ce compte avec son `id` numérique.

## MS3 → MS5 : événement `CourseCompleted`

La complétion d’une inscription et l’écriture de l’événement dans `outbox_events` sont dans la même transaction MySQL. Le publisher planifié publie sur :

- exchange durable `platform.events`;
- routing key `course.completed`.

Payload MS3 : `eventId`, `occurredAt`, `enrollmentId`, `courseId`, `studentId`. Le consommateur MS5 attend `eventId` et un `studentId` positif; son DTO ignore les autres champs. MS5 déclare `gamification.queue` et le binding correspondant. Son traitement déduplique par `eventId` et route les messages rejetés vers sa DLQ.

MS3 utilise les publisher confirms et les mandatory returns. L’outbox garde les événements non publiés et réessaie avec un délai exponentiel plafonné à 60 s. Les tests locaux simulent les confirmations, messages non routables et indisponibilités; ils ne constituent pas un test bout en bout avec RabbitMQ.

## MS3 → MS4 : génération ML

MS4 expose réellement `POST /api/ml-clustering/runs`, protégé par le rôle TUTOR, qui accepte un `RunRequest` contenant `courseId`, `studentIds`, `groupCount`, `criteria`, et des champs optionnels `k` et `algorithm`. Il retourne `202` avec `runId` et `PENDING`. `GET /api/ml-clustering/runs/{runId}` permet de suivre l’état; les assignments ne sont disponibles qu’après `DONE`.

MS3 expose `POST /api/courses/{courseId}/group-generation-requests`, `GET /api/group-generation-requests/{requestId}` et `GET /api/group-generation-requests/{requestId}/assignments`. Un TUTOR fournit `groupCount`, `criteria` et les options `k`/`algorithm`. MS3 dérive `courseId` de l’URI et transmet uniquement les `studentId` des inscriptions `ACTIVE`; MS4 vérifie ensuite les profils auprès de MS2. Le run MS4 et son association au cours ainsi que le sujet JWT demandeur sont persistés dans MS3. Le statut et les assignments sont lus depuis MS4. L’appel Feign relaie le Bearer JWT et utilise les timeouts configurés pour `ml-clustering-service`.

Quand le run est `DONE`, le tuteur accepte la proposition avec `POST /api/group-generation-requests/{requestId}/groups`. MS3 crée tous les groupes (`Groupe 1`, `Groupe 2`…) avec leurs membres, ou aucun : `409` si le run n’est pas terminé ou si un étudiant a déjà un groupe dans ce cours.

MS4 ne fournit pas de clé d’idempotence pour la création. Si MS4 accepte un run mais que la réponse est perdue, MS3 ne peut pas retrouver ce run. De même, une panne de persistance locale après l’acceptation distante peut laisser un run MS4 sans référence MS3; MS3 répond alors 503. Aucun retry automatique du POST n’est configuré, afin d’éviter de créer plusieurs runs.

## MS3 → MS7 : événement `group.published`

`POST /api/groups/{id}/publish` (TUTOR du cours ou ADMIN) répond `202` et enregistre l’événement dans l’outbox. Le publisher l’envoie sur `platform.events`, clé `group.published`; MS7 le lit dans `scheduling.group-published` et crée la session « Kickoff » du groupe, avec ses étudiants.

```json
{"eventId":"…","groupId":1,"courseId":1,"name":"Groupe 1","tutorId":4,"studentIds":[1,3]}
```

`studentIds` contient tous les membres du groupe. Un groupe vide répond `409`. Publier deux fois ne crée pas deux sessions : MS7 ajoute seulement les participants manquants.

## Eureka, Gateway et RabbitMQ

- Nom Eureka MS3 : `course-group-service`; port par défaut : `8083`.
- MS3→MS2 et MS3→MS4 utilisent des clients Feign nommés par leur service Eureka.
- La Gateway route `/api/courses/**`, `/api/groups/**`, `/api/enrollments/**` et `/api/group-generation-requests/**` vers `lb://course-group-service`.
- RabbitMQ local par défaut : `localhost:5672`, `guest/guest` via valeurs de repli. Dans un conteneur, le compte `guest` du broker partagé est normalement limité aux connexions locales au broker. Utiliser un compte applicatif fourni par variables d’environnement; ne pas changer le broker commun sans coordination MS5/MS7.

## Vérification

- MS3 : `mvn clean test` — 90 tests réussis.
- MS5 : tests ciblés `CourseCompletedConsumerTests` et `RabbitMQConfigTests` — 14 tests réussis. Ils utilisent H2 et testent directement le consommateur/la configuration, sans publication réelle au broker.
- MS7 : `mvn test` — 3 tests réussis; ils utilisent H2 et désactivent les listeners Rabbit.
- MS4 : `RunApiTest` — 23 tests réussis; les intégrations externes sont simulées. Les logs de test montrent que MongoDB local n’était pas disponible, mais le test est passé.

Ces résultats prouvent des contrats et comportements unitaires/intégration simulée; ils ne prouvent pas une communication réseau réelle entre les services.
