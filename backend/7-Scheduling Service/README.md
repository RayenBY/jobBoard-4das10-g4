# Scheduling Service (MS7)

Spring Boot microservice for sessions, rooms, availabilities, participants, reminders and deadlines.
Database: **H2** (its own file database, `scheduling_db`). Port: 8087.

## Run with Docker
```bash
docker compose up -d --build
```
| Tool | URL | Login |
|---|---|---|
| Swagger through the Gateway | http://localhost:8089/swagger-ui.html | bearer token |
| Eureka | http://localhost:8761 | |
| Keycloak | http://localhost:8180 | admin / admin |
| RabbitMQ | http://localhost:15672 | guest / guest |
| Prometheus | http://localhost:9090 | |
| Grafana (import dashboard 4701) | http://localhost:3000 | admin / admin |

Demo passwords only: do not use them on a public server.

## Get a token (demo users: admin, tutor, student; password = user name)
```bash
curl -s http://localhost:8180/realms/jobboard/protocol/openid-connect/token \
  -d grant_type=password -d client_id=jobboard-client -d username=admin -d password=admin
```
## Call through the Gateway
```bash
curl -i http://localhost:8089/api/scheduling/rooms -H "Authorization: Bearer $TOKEN"
```

## Security
| Action | Roles |
|---|---|
| Read | any authenticated user |
| Write rooms | ADMIN |
| Write sessions and deadlines, invite, remove, record attendance | TUTOR, ADMIN |
| Availabilities, reminders, answer an invitation | any authenticated user |

## Business rules
- A room cannot be booked twice on the same time slot, and its capacity is respected (409).
- `endAt` is after `startAt`; a DONE or CANCELLED session is final.
- A user cannot be invited twice, or have overlapping availabilities.
- A new deadline is in the future; a reminder comes before its session or deadline.

## Communication
- OpenFeign: `user-service` (checks users, forwards the token), `group-feedback-service` (hello).
- RabbitMQ: publishes `attendance.recorded` and `session.completed`, consumes `group.published`.

## Tests
`mvn test`
