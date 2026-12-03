# Student Cards Service (MS1)

Creates a card for every student and every teacher. The card design depends on its program (class card or teacher card).
Later: QR code and Apple Wallet pass.
Port `8081`. Gateway route: `/api/cards/**`.

This service is a **Eureka client**: it registers at startup under the name `student-card-service`
(shown as `STUDENT-CARD-SERVICE` in the Eureka dashboard).

## Useful links (service running locally)

| What | Link |
|------|------|
| Test endpoint | http://localhost:8081/api/cards/hello |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OpenAPI JSON | http://localhost:8081/v3/api-docs |
| Eureka dashboard | http://localhost:8761 |
| Health (Actuator) | http://localhost:8081/actuator/health |
| Test endpoint through the Gateway | http://localhost:8089/api/cards/hello |
| Gateway Swagger portal (choose "Student Cards") | http://localhost:8089/swagger-ui.html |

## Run locally

Start order: **1) MariaDB (XAMPP), 2) Eureka, 3) this service, 4) the Gateway**.

1. Start MariaDB in XAMPP (port 3306, user `root`, empty password). The database `student_card_db` is created automatically.
2. Start the Eureka server (see `backend/0-Eureka-Server/README.md`), available on http://localhost:8761.
3. Run `StudentCardServiceApplication` from IntelliJ.
4. Wait about 30-40 seconds: the status in Eureka is DOWN at first, then UP.

Settings can be changed with environment variables, without editing any file:
`SERVER_PORT` (default 8081), `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `EUREKA_URI`.

## Endpoints

| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/cards/hello` | Test: returns a JSON with the message, the service name, the port that answered and a timestamp |

All endpoints of this service live under `/api/cards/**`, so one Gateway route covers all of them.

## API Gateway integration

The service is reachable through the common Gateway (`backend/0-API-Gateway`, port **8089**).
Clients call the Gateway. The Gateway asks Eureka for the address of `student-card-service` and forwards the request.
The path is forwarded unchanged, which is why the controller is mapped on `/api/cards`.

### What was added in the Gateway (`application.properties`)

```properties
# API route
spring.cloud.gateway.server.webflux.routes[10].id=STUDENT-CARDS
spring.cloud.gateway.server.webflux.routes[10].uri=lb://student-card-service
spring.cloud.gateway.server.webflux.routes[10].predicates[0]=Path=/api/cards/**

# Swagger docs route
spring.cloud.gateway.server.webflux.routes[11].id=STUDENT-CARDS-DOCS
spring.cloud.gateway.server.webflux.routes[11].uri=lb://student-card-service
spring.cloud.gateway.server.webflux.routes[11].predicates[0]=Path=/cards/v3/api-docs
spring.cloud.gateway.server.webflux.routes[11].filters[0]=RewritePath=/cards/v3/api-docs, /v3/api-docs
spring.cloud.gateway.server.webflux.routes[11].filters[1]=PreserveHostHeader

# Entry in the unified Swagger portal
springdoc.swagger-ui.urls[5].name=Student Cards
springdoc.swagger-ui.urls[5].url=/cards/v3/api-docs
```

- `lb://student-card-service`: `lb` means load-balanced; the name must match `spring.application.name`.
- The docs route rewrites `/cards/v3/api-docs` to `/v3/api-docs`, the address where springdoc publishes the OpenAPI JSON.

### Verification

1. Start MariaDB, Eureka, this service, then the Gateway. In http://localhost:8761 both `STUDENT-CARD-SERVICE` and `GATEWAY` must be UP.
2. Direct call: http://localhost:8081/api/cards/hello returns the JSON.
3. Through the Gateway: http://localhost:8089/api/cards/hello returns the same JSON.
4. Docs through the Gateway: http://localhost:8089/cards/v3/api-docs returns the OpenAPI JSON.
5. Swagger portal: http://localhost:8089/swagger-ui.html, choose **Student Cards**, then `GET /api/cards/hello` -> Try it out -> Execute -> 200.

![Swagger through the Gateway](docs/swagger-gateway.png)

### Postman

The request `Student Cards (MS1) > Hello` is in the team collection
`backend/0-API-Gateway/docs/JobBoard-ApiGateway.postman_collection.json`
(variable `gateway` = `http://localhost:8089`).

### Load balancing (two instances)

The route uses `lb://`, so the Gateway spreads the requests over all instances of the service
(Round Robin by default: instance A, instance B, instance A, ...).

1. In IntelliJ, copy the run configuration of `StudentCardServiceApplication` and add the environment variable `SERVER_PORT=8091`.
2. Start both instances. In Eureka, `STUDENT-CARD-SERVICE` shows **2 instances**, both UP.
3. Wait about 1 minute (the Gateway refreshes its copy of the Eureka registry every ~30 s).
4. Call http://localhost:8089/api/cards/hello several times: the `port` field in the JSON alternates between `8081` and `8091`.

![Eureka with two instances](docs/eureka-two-instances.png)
![Answer from instance 8081](docs/load-balancing-8081.png)
![Answer from instance 8091](docs/load-balancing-8091.png)

## Database

Database `student_card_db` (MariaDB). Tables created by Hibernate (`ddl-auto: update`):
`card_program`, `card`, `pass_registration`, `card_notification`, `processed_event`.

## To do

- Repositories, seed data, card DTOs, service and controller.
- Keycloak security (JWT).
- OpenFeign call to User-Profiling, RabbitMQ consumer for profile updates, notification worker.
- QR code and Apple Wallet pass (PassKit endpoints under `/api/cards/wallet/v1/...`).
