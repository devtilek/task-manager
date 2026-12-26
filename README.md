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

Optional: `GET /api/tasks?userId=<uuid>` lists only tasks owned by that user. Omitting `userId` preserves the unfiltered response. An owner with no tasks returns `200 OK` with `[]`; a malformed UUID returns `400 Bad Request`.

Filter tasks by owner:

```bash
curl "http://localhost:8080/api/tasks?userId=00000000-0000-0000-0000-000000000001"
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
- `400 Bad Request` for validation errors, malformed JSON request bodies, and malformed UUID values in request parameters or path variables.

Errors caused by an invalid UUID use the standard error response with `timestamp`, `status`, `error`, and `message` fields. The message identifies both the parameter location and its name (for example, `request parameter: userId` or `path variable: id`) without echoing the supplied value.

Malformed JSON request bodies return the same standard error shape with the message `Malformed request body`. The response does not include parser details or submitted body content.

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
- Deleting a user also deletes their tasks through the JPA relationship.
- Local PostgreSQL credentials in `docker-compose.yml` are development defaults only. Use separate, strong credentials and environment variables outside local development.
