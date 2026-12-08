# Anime and Manga Tracker Backend

Kotlin Spring Boot API for the Anime and Manga Tracker.

Frontend repository:
[CST438-FA26-Team6/Project3](https://github.com/CST438-FA26-Team6/Project3)

For detailed verification and troubleshooting steps, see
[`docs/runbook.md`](docs/runbook.md).

## Requirements

To run the local stack:

- Git
- Docker Desktop with Docker Compose

To run the tests directly:

- Java 21
- Docker Desktop, because the integration tests use Testcontainers

Gradle does not need to be installed. The repository includes the Gradle
wrapper.

### Select Java 21 on macOS

The backend requires Java 21. If `java -version` reports another version,
install a Java 21 JDK (such as Temurin 21), then select it in the terminal:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

The output should begin with `openjdk version "21"`. Run these commands in
each new terminal before running the Gradle tests, or add the first two lines
to `~/.zshrc` to make the selection persistent.

## Clone both repositories

The frontend and backend must be cloned into the same parent folder:

```text
Project3-workspace/
├── Project3/
└── Project3-backend/
```

Create that layout with:

```bash
mkdir Project3-workspace
cd Project3-workspace
git clone https://github.com/CST438-FA26-Team6/Project3.git
git clone https://github.com/CST438-FA26-Team6/Project3-backend.git
```

## Setup order

The clone order does not matter, but start the projects in this order:

1. Start this backend API and PostgreSQL with Docker Compose.
2. Confirm `http://localhost:8080/actuator/health` reports a status of `UP`.
3. Start the Expo frontend from the sibling `Project3` folder.

The backend must be ready first because the frontend sends its API requests to
`http://localhost:8080`.

Then configure the backend:

```bash
cd Project3-backend
cp .env.example .env
```

The example environment file contains development-only values that are safe
for a local Docker stack. Do not reuse them in production.

Google and GitHub OAuth credentials are optional for starting the API and
running the automated tests. Leave those values blank unless the team gives
you test credentials privately. Never commit a populated `.env` file or real
credentials.

Visitors can use the seeded demo account without configuring OAuth. Its
credentials are intentionally public and only have the normal `USER` role:

```text
Username: demo
Password: demo-password
```

To test administrator-only features locally, use the seeded admin account:

```text
Username: admin-demo
Password: admin-password
```

These accounts are inserted only when you manually run `scripts/seed.sql`
against the local Docker database. Never run this seed against Render,
Supabase, or another hosted database.

Run the seed script below before using this account.

## Start the API and PostgreSQL

Make sure Docker Desktop is running, then run:

```bash
docker compose up --build
```

The first build can take several minutes. When startup finishes, open a second
terminal and verify the API:

```bash
curl http://localhost:8080/actuator/health
```

Expected response:

```json
{"status":"UP"}
```

API documentation is available at:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI YAML: `http://localhost:8080/openapi.yaml`
- Generated OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Deployed API documentation:

- [Swagger UI](https://anime-manga-tracker-api.onrender.com/swagger-ui/index.html)
- [OpenAPI JSON](https://anime-manga-tracker-api.onrender.com/v3/api-docs)

The API uses port `8080`, and PostgreSQL uses port `5432`.

To start the frontend in a second terminal, follow the
[frontend README](https://github.com/CST438-FA26-Team6/Project3#readme).

## Load sample titles

After the API has started and created the tables, run:

```bash
docker compose exec -T db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < scripts/seed.sql
```

The seed script is safe to run more than once. Confirm the rows with:

```bash
docker compose exec db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT id, title, media_type, total_episodes_chapters FROM titles ORDER BY title;"'
```

Verify the demo login:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo-password"}'
```

The response should contain an application JWT and the demo user with the
`USER` role.

Verify the local administrator login:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin-demo","password":"admin-password"}'
```

The response should contain an application JWT and a user with the `ADMIN`
role. Configure the frontend to use `http://localhost:8080`, then sign in with
the same credentials to test administrator screens.

## Run the tests

Keep Docker Desktop running, then run:

```bash
./gradlew clean check
```

On Windows PowerShell, use:

```powershell
.\gradlew.bat clean check
```

The command runs the full test suite and verifies the 70% service-line
coverage requirement. The HTML coverage report is generated at
`build/reports/jacoco/test/html/index.html`.

## Useful Docker commands

Run in the background:

```bash
docker compose up --build -d
```

Check container status:

```bash
docker compose ps
```

Follow API logs:

```bash
docker compose logs -f api
```

Stop the stack while preserving database data:

```bash
docker compose down
```

Delete the local containers and database volume:

```bash
docker compose down -v
```

The final command permanently deletes only the local Docker database volume.
