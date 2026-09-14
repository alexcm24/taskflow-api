# TaskFlow API

A REST API for managing **projects** and their **tasks**, built with
Spring Boot 3.2, Spring Data JPA, Bean Validation and PostgreSQL. The schema
is managed with Flyway, and the service and its database run with Docker Compose.

## Requirements

- **JDK 17–21** (Spring Boot 3.2 baseline; the build enforces this range)
- Maven 3.9+
- Docker (for the database, the container image and the integration tests)

If your default JDK is newer than 21, point the build at a compatible one:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

## Run

Everything in containers:

```bash
docker compose up --build
```

Or only the database in a container and the API from Maven:

```bash
docker compose up -d db
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. It connects to
`jdbc:postgresql://localhost:5434/taskflow` by default; override with
`DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/health`

## Database

Two tables, `projects` and `tasks`, linked by a `project_id` foreign key with
`ON DELETE CASCADE`. Status and priority are stored as text with `CHECK`
constraints, and tasks are indexed by project plus status and by project plus
priority, matching the list filters.

Flyway creates the schema from `src/main/resources/db/migration`. Hibernate
only validates that the entities match it (`ddl-auto: validate`).

## Test

```bash
mvn verify
```

Runs service unit tests (Mockito), controller web-slice tests (`@WebMvcTest`),
and full-context integration tests against a real PostgreSQL database started
by Testcontainers. Docker must be running.

### Postman

`postman/taskflow.postman_collection.json` covers every endpoint with success
and error paths: 36 requests, each with test assertions on the status code
and response body. Import it into Postman, or run it from the command line
with Newman while the API is running:

```bash
npx newman run postman/taskflow.postman_collection.json
```

## CI

GitHub Actions runs on every pull request and every push to `main`:

- `mvn verify`, including the Testcontainers integration tests
- the Postman collection through Newman, against the packaged API and a PostgreSQL service

## Endpoints

Base path: `/api`

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/projects` | List projects (paginated) |
| `POST` | `/projects` | Create a project |
| `GET` | `/projects/{id}` | Get a project |
| `PUT` | `/projects/{id}` | Update a project |
| `DELETE` | `/projects/{id}` | Delete a project and its tasks |
| `GET` | `/projects/{projectId}/tasks` | List tasks in a project (paginated; `?status=&priority=` filters) |
| `POST` | `/projects/{projectId}/tasks` | Create a task in a project |
| `GET` | `/tasks/{id}` | Get a task |
| `PUT` | `/tasks/{id}` | Update a task |
| `DELETE` | `/tasks/{id}` | Delete a task |

### Pagination

List endpoints accept `?page=`, `?size=`, and `?sort=field,dir` (default
`size=20`, `sort=createdAt,desc`) and return:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

### Enums

- `status`: `TODO`, `IN_PROGRESS`, `DONE` (defaults to `TODO` on create)
- `priority`: `LOW`, `MEDIUM`, `HIGH` (defaults to `MEDIUM` on create)

On task **update**, `title`, `status`, and `priority` are required (full replace).

### Errors

Failures return RFC 7807 `application/problem+json`:

| Status | Title | When |
| --- | --- | --- |
| 400 | `Validation error` | A field breaks a validation rule; includes an `errors` map |
| 400 | `Malformed request body` | The body isn't valid JSON, or a value has the wrong type (like an unknown enum) |
| 400 | `Invalid request parameter` | A path or query parameter can't be converted (like a bad UUID) |
| 404 | `Resource not found` | No project or task with that ID |

```json
{
  "title": "Validation error",
  "status": 400,
  "detail": "Request validation failed",
  "errors": { "name": "must not be blank" }
}
```

## Example

```bash
# create a project
curl -s -X POST localhost:8080/api/projects \
  -H 'Content-Type: application/json' \
  -d '{"name":"Launch","description":"Q1 launch"}'

# add a task (use the id from the response above)
curl -s -X POST localhost:8080/api/projects/<projectId>/tasks \
  -H 'Content-Type: application/json' \
  -d '{"title":"Draft copy","priority":"HIGH"}'

# list tasks
curl -s localhost:8080/api/projects/<projectId>/tasks
```

## Project layout

```
controller/   REST endpoints (projects, tasks, health)
service/      transactional business logic
repository/   Spring Data JPA repositories
model/        JPA entities + enums
dto/          request/response records
mapper/       entity <-> DTO mapping
exception/    ResourceNotFoundException + global @RestControllerAdvice
config/       JPA auditing, OpenAPI metadata

src/main/resources/db/migration/   Flyway SQL migrations
postman/                           Postman collection
```
