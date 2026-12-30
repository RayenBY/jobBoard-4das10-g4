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
| `POST` | `/api/courses/{id}/enrollments` | Inscrire un étudiant après vérification MS2 |
| `GET` | `/api/groups/{id}` | Lire un groupe |
| `PUT` | `/api/groups/{id}/members` | Ajouter/retirer les membres explicitement indiqués |
| `POST` | `/api/enrollments/{id}/complete` | Compléter une inscription et enregistrer l’événement outbox |

Il n’existe actuellement ni endpoint de création générique de groupe, ni endpoint de liste des inscriptions, ni endpoints MS3 de validation, versionnage ou génération automatique des groupes.

Les controllers délèguent aux services métier, qui utilisent les repositories JPA. L’API est stateless et protégée par JWT Keycloak. Les lectures API demandent un rôle SKILLOOM reconnu; les écritures de cours, la gestion des membres et la complétion exigent TUTOR ou ADMIN. Le contrôle de propriété des cours/groupes par le tuteur n’est pas implémenté.

Swagger/OpenAPI décrit les endpoints présents et le schéma Bearer JWT. Il reste privé par défaut; le rendre public pour le développement exige explicitement `MS3_SWAGGER_PUBLIC=true`.

## MS3 → MS2 : vérification de profils via OpenFeign

`Ms2HelloClient` utilise Eureka sous le nom `user-service` et appelle :

- `GET /api/profiles/{id}` pour vérifier un profil;
- `GET /api/users/hello` pour le endpoint de communication de test.

`FeignAuthConfig` transmet le JWT courant dans l’en-tête `Authorization: Bearer ...`. Les timeouts configurés pour `user-service` sont de 2 s à la connexion et 5 s à la lecture. MS3 conserve les erreurs HTTP client de MS2 (`400`, `401`, `403`, `404`, etc.); les erreurs serveur ou de transport deviennent `503`.

**Identité non résolue :** MS3 stocke les identifiants numériques `studentId` et `userId`. MS2 expose `ProfileResponse.id` (numérique) et `accountId` (UUID). Le dépôt ne prouve pas que `accountId` correspond au claim JWT `sub`; aucune conversion ni hypothèse de correspondance n’est réalisée par MS3. MS2 ne déclare pas actuellement de validation JWT Resource Server.

## MS3 → MS5 : événement `CourseCompleted`

La complétion d’une inscription et l’écriture de l’événement dans `outbox_events` sont dans la même transaction MySQL. Le publisher planifié publie sur :

- exchange durable `platform.events`;
- routing key `course.completed`.

Payload MS3 : `eventId`, `occurredAt`, `enrollmentId`, `courseId`, `studentId`. Le consommateur MS5 attend `eventId` et un `studentId` positif; son DTO ignore les autres champs. MS5 déclare `gamification.queue` et le binding correspondant. Son traitement déduplique par `eventId` et route les messages rejetés vers sa DLQ.

MS3 utilise les publisher confirms et les mandatory returns. L’outbox garde les événements non publiés et réessaie avec un délai exponentiel plafonné à 60 s. Les tests locaux simulent les confirmations, messages non routables et indisponibilités; ils ne constituent pas un test bout en bout avec RabbitMQ.

## MS3 → MS4 : génération ML

MS4 expose réellement `POST /api/ml-clustering/runs`, protégé par le rôle TUTOR, qui accepte un `RunRequest` contenant `courseId`, `studentIds`, `groupCount`, `criteria`, et des champs optionnels `k` et `algorithm`. Il retourne `202` avec `runId` et `PENDING`. `GET /api/ml-clustering/runs/{runId}` permet de suivre l’état; les assignments ne sont disponibles qu’après `DONE`.

MS3 expose `POST /api/courses/{courseId}/group-generation-requests`, `GET /api/group-generation-requests/{requestId}` et `GET /api/group-generation-requests/{requestId}/assignments`. Un TUTOR fournit `groupCount`, `criteria` et les options `k`/`algorithm`. MS3 dérive `courseId` de l’URI et transmet uniquement les `studentId` des inscriptions `ACTIVE`; MS4 vérifie ensuite les profils auprès de MS2. Le run MS4 et son association au cours ainsi que le sujet JWT demandeur sont persistés dans MS3. Le statut et les assignments sont lus depuis MS4. L’appel Feign relaie le Bearer JWT et utilise les timeouts configurés pour `ml-clustering-service`.

MS4 ne fournit pas de clé d’idempotence pour la création. Si MS4 accepte un run mais que la réponse est perdue, MS3 ne peut pas retrouver ce run. De même, une panne de persistance locale après l’acceptation distante peut laisser un run MS4 sans référence MS3; MS3 répond alors 503. Aucun retry automatique du POST n’est configuré, afin d’éviter de créer plusieurs runs.

## MS3 → MS7 : `group.published` — contrôle de propriété bloquant

MS7 consomme l’événement sur `platform.events`, clé `group.published`, queue `scheduling.group-published`. Son payload exact est `groupId`, `courseId`, `name`, `tutorId`, `studentIds`.

Le contrat d’événement est confirmé, mais MS3 ne publie pas encore `group.published`. La publication doit être une opération explicite et vérifier l’existence du groupe et du cours, l’autorisation du tuteur, ainsi que la validité et la présence des étudiants. Le modèle actuel ne permet pas de confirmer de façon fiable que le `sub` JWT correspond au `Course.tutorId` numérique : l’UUID d’Auth et le `UserProfile.accountId` sont décrits, mais la synchronisation effective et un endpoint MS2 de résolution du profil courant ne sont pas établis. Le sens des rôles `OWNER`/`MEMBER` ne permet pas non plus de déduire la propriété. L’endpoint et la publication sont donc bloqués jusqu’à confirmation du contrat d’identité.

Proposition à valider avec l’équipe MS2/Auth : MS2 valide le JWT, prend `sub` comme UUID du compte, résout `UserProfile.accountId` et expose un endpoint authentifié `GET /api/profiles/me` retournant le profil numérique. MS3 pourra alors comparer ce profil au `Course.tutorId` et vérifier les étudiants avant de construire exactement `groupId`, `courseId`, `name`, `tutorId`, `studentIds` dans l’outbox. Cette proposition nécessite l’approbation de l’équipe avant toute modification de MS2.

## Eureka, Gateway et RabbitMQ

- Nom Eureka MS3 : `course-group-service`; port par défaut : `8083`.
- MS3→MS2 et MS3→MS4 utilisent des clients Feign nommés par leur service Eureka.
- La Gateway doit router `/api/courses/**`, `/api/groups/**` et `/api/enrollments/**` vers `lb://course-group-service`. L’ajout des routes Groups et Enrollments existe dans la configuration Gateway locale.
- RabbitMQ local par défaut : `localhost:5672`, `guest/guest` via valeurs de repli. Dans un conteneur, le compte `guest` du broker partagé est normalement limité aux connexions locales au broker. Utiliser un compte applicatif fourni par variables d’environnement; ne pas changer le broker commun sans coordination MS5/MS7.

## Vérification

- MS3 : `mvn clean test` — 78 tests réussis dans la dernière exécution de cette mission.
- MS5 : tests ciblés `CourseCompletedConsumerTests` et `RabbitMQConfigTests` — 14 tests réussis. Ils utilisent H2 et testent directement le consommateur/la configuration, sans publication réelle au broker.
- MS7 : `mvn test` — 3 tests réussis; ils utilisent H2 et désactivent les listeners Rabbit.
- MS4 : `RunApiTest` — 23 tests réussis; les intégrations externes sont simulées. Les logs de test montrent que MongoDB local n’était pas disponible, mais le test est passé.

Ces résultats prouvent des contrats et comportements unitaires/intégration simulée; ils ne prouvent pas une communication réseau réelle entre les services.
