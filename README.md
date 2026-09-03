# TaskFlow API

A small REST API for managing **projects** and their **tasks**, built with
Spring Boot 3.2, Spring Data JPA, Bean Validation, and an in-memory H2 database.

## Requirements

- **JDK 17–21** (Spring Boot 3.2 baseline; the build enforces this range)
- Maven 3.9+

If your default JDK is newer than 21, point the build at a compatible one:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

## Run

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:taskflowdb`, user `sa`, no password)
- Health: `http://localhost:8080/health`

Data lives in memory and is reset on every restart.

## Test

```bash
mvn verify
```

Runs service unit tests (Mockito), controller web-slice tests (`@WebMvcTest`),
and a full-context integration test against H2.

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

Failures return RFC 7807 `application/problem+json`. Validation errors include
a field map:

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
```
