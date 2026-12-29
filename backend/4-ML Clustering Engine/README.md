# ML Clustering Engine (MS4)

Microservice that proposes balanced student groups. It finds the typical profiles of a class (k-means or k-prototypes),
then spreads them between the groups. It only proposes: the teacher decides.

| Part | Technology | Port |
|---|---|---|
| Service (`src/`) | Java 17, Spring Boot 3.3.5, Eureka, OpenFeign, Resilience4j, Keycloak | `8084` |
| Engine (`engine/`), private | Python, FastAPI, scikit-learn | `8094` |
| Database | MongoDB (`clustering_db`) | `27017` |
| Page of the teacher (`ui/`) | Streamlit | `8501` |

## Run

Order: Keycloak (`docker compose up -d keycloak` from `7-Scheduling Service`), Eureka, MS2, the Gateway, then MS4 (from this folder):

```bash
docker compose up -d --build
```

To run the service from IntelliJ, start only the rest, then `MlClusteringServiceApplication`:

```bash
docker compose up -d --build clustering-db clustering-engine clustering-ui
```

MS4 needs several students. This creates 12 demo accounts (`student1` / `student1`, ...) and their profiles in MS2:

```bash
python docs/demo_students.py
```

Then open http://localhost:8501 and log in with `tutor` / `tutor`.

## How it works

```
Teacher -> Gateway -> MS4 : POST /runs            -> 202 + runId, at once
                      MS4 -> MS2 (OpenFeign)      : profiles of the students, 3 tries
                      MS4 -> Python engine        : groups
                      MS4 -> MongoDB              : result, then the run is DONE
Teacher -> Gateway -> MS4 : GET /runs/{id}        : PENDING, RUNNING, DONE or FAILED
```

The engine works in 5 steps (`engine/grouping.py`):

1. **Prepare**: turns each profile into numbers, with the weights of the teacher.
2. **Cluster**: finds the typical profiles. The number `k` is given, or chosen with the silhouette score (2 to 6).
3. **Distribute**: each group receives in turn one student of each typical profile.
4. **Balance**: swaps students while it makes the groups more alike.
5. **Measure**: quality of the proposal.

`academicLevel` is a free text in MS2. The engine reads its first number: `4DAS10` = 4, `L3` = 3, `M1` = 4 (after the licence).

## API

Prefix: `/api/ml-clustering`. No token: `401`. Wrong role: `403`.

| Method | URL | Role | Description |
|---|---|---|---|
| POST | `/runs` | TUTOR | Start a generation (`202`, `400`) |
| GET | `/runs` | TUTOR, ADMIN | History (`200`) |
| GET | `/runs/{id}` | TUTOR | Status and parameters (`200`, `404`) |
| GET | `/runs/{id}/clusters` | TUTOR | Typical profiles (`200`, `404`, `409`) |
| GET | `/runs/{id}/assignments` | TUTOR | Proposed groups (`200`, `404`, `409`) |
| GET | `/runs/{id}/quality` | TUTOR | Quality (`200`, `404`, `409`) |
| DELETE | `/runs/{id}` | ADMIN | Delete a finished run (`204`, `404`, `409`) |

`409`: the run is not finished, or it failed. `503`: MongoDB does not answer.

```json
{ "courseId": 12, "studentIds": [1, 2, 3, 4, 5, 6], "groupCount": 2,
  "criteria": { "academicLevel": 0.4, "skills": 0.4, "learningStyle": 0.2 } }
```

- Criteria: `academicLevel`, `skills`, `learningStyle`, `weeklyHours`, `interests`. Their total must be 1.
- Optional: `k` and `algorithm` (`KMEANS` by default, or `KPROTOTYPES`).
- `gpaStdDev`: difference of level between the groups, the lower the better. `skillCoverage`: share of the skills present in each group.

`GET /api/clustering/hello` is the test endpoint. Swagger: through the Gateway, http://localhost:8089/swagger-ui.html, *ML Clustering*.

### Calling MS4 from another microservice (MS3)

`@FeignClient(name = "ml-clustering-service")`, with the token of the teacher. Send `POST /runs`, then read `GET /runs/{id}`
until the status is `DONE`, then `GET /runs/{id}/assignments`.

## Settings

| Variable | Default |
|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017/clustering_db?serverSelectionTimeoutMS=3000` |
| `ENGINE_URL` | `http://localhost:8094` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` |
| `USER_SERVICE_URL` | empty: MS2 is found in Eureka |
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/jobboard` |
| `KEYCLOAK_JWKS` | `http://localhost:8180/realms/jobboard/protocol/openid-connect/certs` |

## Tests

```bash
mvn test
docker compose run --rm --no-deps clustering-engine python -m pytest -q
```

25 tests for the service (without Keycloak, MS2, the engine and MongoDB) and 27 for the engine.
Postman: `docs/MlClustering.postman_collection.json`.
