# Task Manager

A Spring Boot REST API for managing users and their tasks.

## Stack

- Java 17
- Spring Boot
- Spring Data JPA / Hibernate
- PostgreSQL
- MapStruct
- Lombok
- Gradle

## Run PostgreSQL

```bash
docker compose up -d
```

The default database configuration is:

- Database: `task_manager`
- Username: `postgres`
- Password: `postgres`
- Port: `5432`

You can override the connection with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables.

## Run the application

```bash
./gradlew bootRun
```

On Windows:

```powershell
.\gradlew.bat bootRun
```

## API

### Users

- `GET /api/users` - get all users
- `GET /api/users/{id}` - get a user
- `POST /api/users` - create a user
- `PUT /api/users/{id}` - update a user
- `DELETE /api/users/{id}` - delete a user and their tasks

Create user:

```json
{
  "name": "Aktilek"
}
```

### Tasks

- `GET /api/tasks` - get all tasks
- `GET /api/tasks/{id}` - get a task
- `POST /api/tasks` - create a task
- `PUT /api/tasks/{id}` - update a task
- `DELETE /api/tasks/{id}` - delete a task
- `GET /api/tasks/page?page=0&size=20` - get a page of tasks

The paginated endpoint returns Spring Data page metadata, including `content`, `totalElements`, `totalPages`, `number`, and `size`. Page indexes start at zero. The default page size is 20 and the maximum is 100. Page indexes from 0 through 10,000 are accepted to avoid unbounded deep-offset queries. Tasks are ordered by ID ascending for stable page boundaries. Invalid page indexes or sizes return `400 Bad Request`.

The paginated endpoint also accepts the optional `userId` parameter to return only tasks owned by that user:

```bash
curl "http://localhost:8080/api/tasks/page?page=0&size=20&userId=00000000-0000-0000-0000-000000000001"
```

When `userId` is omitted, the endpoint returns a page across all tasks. A valid owner with no tasks receives an empty `content` array and zero matching elements. A malformed UUID returns `400 Bad Request`.

Optional: `GET /api/tasks?userId=<uuid>` lists only tasks owned by that user. Omitting `userId` preserves the unfiltered response. An owner with no tasks returns `200 OK` with `[]`; a malformed UUID returns `400 Bad Request`.

Filter tasks by owner:

```bash
curl "http://localhost:8080/api/tasks?userId=00000000-0000-0000-0000-000000000001"
```

Get the second page with two tasks:

```bash
curl "http://localhost:8080/api/tasks/page?page=1&size=2"
```

Create task:

```json
{
  "title": "Learn Spring Boot",
  "description": "Build a REST API with Spring Boot",
  "userId": "USER_UUID"
}
```

## Error handling

The API returns:

- `404 Not Found` for missing users/tasks.
- `400 Bad Request` for validation errors, malformed UUID values, and invalid pagination parameters.

Errors caused by an invalid UUID use the standard error response with `timestamp`, `status`, `error`, and `message` fields. The message identifies the invalid parameter name without echoing the supplied value.

For example, this request uses an invalid UUID and returns `400 Bad Request`:

```bash
curl -i "http://localhost:8080/api/tasks?userId=not-a-uuid"
```

## Testing

Run the fast service unit tests without starting PostgreSQL:

```bash
./gradlew test --tests 'com.taskmanager.taskmanager.service.*'
```

On Windows PowerShell:

```powershell
.\gradlew.bat test --tests "com.taskmanager.taskmanager.service.*"
```

The repository also contains a Spring Boot application-context test. To run the **full** test suite, start PostgreSQL with `docker compose up -d` first and then run `./gradlew test`. The GitHub Actions workflow starts an ephemeral PostgreSQL 17 service, waits for its health check, and runs `./gradlew bootJar test --no-daemon` on pushes and pull requests. This builds the executable JAR and runs the full test suite, including the Spring Boot application-context test. CI database credentials are disposable and are not production secrets.

## Development notes

- API validation uses Jakarta Bean Validation on incoming DTOs.
- Task creation requires an existing user ID; missing users and tasks return HTTP 404.
- The task table has an index on `user_id` to support owner-filtered task lookups without scanning the full table.
- Deleting a user also deletes their tasks through the JPA relationship.
- Local PostgreSQL credentials in `docker-compose.yml` are development defaults only. Use separate, strong credentials and environment variables outside local development.
