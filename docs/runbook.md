# Backend Onboarding Runbook

This runbook is for a visitor testing the backend on a new laptop. It assumes
only the files and instructions in this repository are available.

## 1. Prerequisites

Install and start:

- Git
- Docker Desktop with Docker Compose
- Java 21 for running the Gradle test suite

Check the tools:

```bash
git --version
docker --version
docker compose version
java -version
```

The Java output must report version 21. Gradle itself does not need to be
installed.

## 2. Clone both default branches

The two repositories must be sibling folders under one parent directory:

```bash
mkdir Project3-workspace
cd Project3-workspace
git clone https://github.com/CST438-FA26-Team6/Project3.git
git clone https://github.com/CST438-FA26-Team6/Project3-backend.git
cd Project3-backend
git branch --show-current
```

Both repositories should be on `main`. Keep this folder layout because the
frontend instructions use the same shared workspace.

## 3. Create the local configuration

```bash
cp .env.example .env
```

The provided values are only for local development. The API and tests do not
need real Google or GitHub credentials. OAuth login will not work while the
four provider values are blank.

Do not put production passwords, OAuth secrets, or other real credentials in
the repository.

The seeded demo credentials are intentionally public and belong to a normal
`USER` account:

```text
Username: demo
Password: demo-password
```

## 4. Start the local stack

```bash
docker compose up --build
```

Leave this terminal running. Startup is complete when the logs report that
the Spring Boot application has started without an error. In another terminal,
run:

```bash
docker compose ps
curl http://localhost:8080/actuator/health
```

Both `api` and `db` should be running. The health request should return:

```json
{"status":"UP"}
```

Open `http://localhost:8080/swagger-ui.html` to view and try the API
documentation. The source specification is available at
`http://localhost:8080/openapi.yaml`.

## 5. Load and verify sample data

Run the seed after the API has created its database tables:

```bash
docker compose exec -T db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < scripts/seed.sql
```

Verify the titles:

```bash
docker compose exec db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT id, title, media_type, total_episodes_chapters FROM titles ORDER BY title;"'
```

The output should contain the sample anime and manga from `scripts/seed.sql`.
The script skips records that already exist.

Verify the seeded demo login:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo-password"}'
```

The response should contain an application JWT and a user whose role is
`USER`.

## 6. Run the test suite

Keep Docker Desktop running because the integration tests start temporary
PostgreSQL containers with Testcontainers.

macOS or Linux:

```bash
./gradlew clean check
```

Windows PowerShell:

```powershell
.\gradlew.bat clean check
```

A successful run ends with `BUILD SUCCESSFUL`. It also enforces the 70%
service-line coverage rule. The HTML coverage report is located at:

```text
build/reports/jacoco/test/html/index.html
```

## 7. Stop or reset the stack

Stop the containers and preserve the database:

```bash
docker compose down
```

Reset all local database data:

```bash
docker compose down -v
```

The `-v` command permanently deletes the local Docker database volume. It
does not affect Supabase or Render.

## 8. Rotate a leaked secret

Rotate a secret if it is exposed, committed, shared incorrectly, or otherwise
requires replacement.

### Step 1: Identify the exposed secret

Before rotating anything, identify which credential was reported as exposed.
Normally you would receive an initial alert, security notification,
secret-scanning result, or incident report with information needed to identify
the affected credential.

Examples:

- GitHub: Check the GitHub Secret Scanning alert to see which credential was detected.
- Google: Check the Google security notification or incident information to identify the affected credential.
- JWT signing key: Check the secret-scanning alert or incident report for `APP_JWT_SECRET_BASE64`.
- Database credential: Check the security alert or incident report to confirm that the production database credential is the affected secret.

Identify the leak:

```text
APP_JWT_SECRET_BASE64
GITHUB_CLIENT_SECRET
GOOGLE_WEB_CLIENT_SECRET
Database credential
```

### APP_JWT_SECRET_BASE64

#### Step 1: Generate a replacement key

1. The backend uses HS256, so generate a new random 32-byte signing key and
   encode it as Base64. HS256 requires at least 256 bits of key material.

2. In Windows PowerShell paste:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

3. macOS/Linux:

```bash
openssl rand -base64 32
```

4. Copy the key.

#### Step 2: Paste that key into Render

1. Login to Render and open the dashboard.
2. Select `anime-manga-tracker-api`.
3. Click on Environment on the left panel.
4. Click on Edit on the right of Environment Variables.
5. Find `APP_JWT_SECRET_BASE64`.
6. In the value, replace the old value with the newly generated key.
7. Click on Save and Deploy.

#### Step 3: Replace the CI key

1. Make a new key again using Step 1 in `APP_JWT_SECRET_BASE64`.
2. Open `https://github.com/CST438-FA26-Team6/Project3-backend`.
3. Click on the Settings tab, which is to the right of Insights.
4. On the left side click on Secrets and variables.
5. Then click on Actions.
6. In Repository secrets click the pencil near `APP_JWT_SECRET_BASE64`.
7. Replace the old value with the newly generated key.
8. Click on Save.

#### Step 4: Replace in Dependabot

1. Make a new key again using Step 1 in `APP_JWT_SECRET_BASE64`.
2. Open `https://github.com/CST438-FA26-Team6/Project3-backend`.
3. Click on the Settings tab, which is to the right of Insights.
4. On the left side click on Secrets and variables.
5. Then click on Dependabot.
6. In Repository secrets click the pencil near `APP_JWT_SECRET_BASE64`.
7. Replace the old value with the newly generated key.
8. Click on Save.

#### Step 5: Replace local `.env`

Make sure that you do not commit this. This is local. If `.gitignore` does not
catch this for any reason, make sure never to commit any secrets.

1. Make a new key again using Step 1 in `APP_JWT_SECRET_BASE64`.
2. Find the file named `.env`.
3. Find:

```env
APP_JWT_SECRET_BASE64=
```

4. Replace the old value with the newly generated key.

#### Step 6: Restart local development

In the terminal run:

```bash
docker compose down
docker compose up --build
```

### GITHUB_CLIENT_SECRET

#### Step 1: Generate a new secret

1. Open the GitHub OAuth application.
2. Sign in to GitHub with the account that owns the OAuth application.
3. Open Settings.
4. Open Developer settings.
5. Select OAuth Apps.
6. Select Anime and Manga Tracker.
7. In the client-secret section press Generate a new client secret.
8. Copy the secret.

#### Step 2: Paste that secret into Render

1. Login to Render and open the dashboard.
2. Select `anime-manga-tracker-api`.
3. Click on Environment on the left panel.
4. Click on Edit on the right of Environment Variables.
5. Find `GITHUB_CLIENT_SECRET`.
6. In the value, replace the old value with the newly generated secret.
7. Click on Save and Deploy.

#### Step 3: Replace local `.env`

Make sure that you do not commit this. This is local. If `.gitignore` does not
catch this for any reason, make sure never to commit any secrets.

1. Find the file named `.env`.
2. Find:

```env
GITHUB_CLIENT_SECRET=
```

3. Replace the old value with the newly generated secret.

#### Step 4: Restart local development

In the terminal run:

```bash
docker compose down
docker compose up --build
```

### GOOGLE_WEB_CLIENT_SECRET

#### Step 1: Generate a new secret

1. Sign in to the Google Cloud Console.
2. Select the Google Cloud project Anime and Manga Tracker.
3. Click on Clients on the left.
4. Find Anime Manga Tracker Web.
5. Find Client secrets.
6. Find the old Client Secret and press on the trash icon to remove it.
7. Press the add button to generate a new secret.
8. Copy the new secret.

#### Step 2: Paste that secret into Render

1. Login to Render and open the dashboard.
2. Select `anime-manga-tracker-api`.
3. Click on Environment on the left panel.
4. Click on Edit on the right of Environment Variables.
5. Find `GOOGLE_WEB_CLIENT_SECRET`.
6. In the value, replace the old value with the newly generated secret.
7. Click on Save and Deploy.

#### Step 3: Replace local `.env`

Make sure that you do not commit this. This is local. If `.gitignore` does not
catch this for any reason, make sure never to commit any secrets.

1. Find the file named `.env`.
2. Find:

```env
GOOGLE_WEB_CLIENT_SECRET=
```

3. Replace the old value with the newly generated secret.

#### Step 4: Restart local development

In the terminal run:

```bash
docker compose down
docker compose up --build
```

### Database credential

#### Step 1: Generate a new Supabase database password

1. Sign in to the Supabase Dashboard.
2. Select the project Project 3.
3. Select AnimeTracker.
4. On the left side go to Database.
5. Select Settings under Configuration.
6. In Database Settings, find Database access and Password access.
7. Press the button to reset the password.
8. Copy the new secret.

#### Step 2: Update the database credential in Render

1. Login to Render and open the dashboard.
2. Select `anime-manga-tracker-api`.
3. Click on Environment on the left panel.
4. Click on Edit on the right of Environment Variables.
5. Find the database variable currently being used for the production Supabase connection.
6. Update the existing database configuration with the newly generated Supabase password.
7. Click on Save and Deploy.

### For each secret after replacing

Wait for the Render deployment to finish.

Verify:

```text
https://anime-manga-tracker-api.onrender.com/actuator/health
```

Confirm the backend reports:

```json
{"status":"UP"}
```

## 14. Database unreachable

Possible signs of a database problem include:

- backend startup failure
- database connection errors in backend logs
- API operations requiring database access failing
- unhealthy application behavior
- database paused

### What the failure may look like

If the production database cannot be reached, one or more of the following may
happen:

- the backend fails to start
- Render reports that the service is unavailable or unhealthy
- `/actuator/health` reports `"status":"DOWN"`
- database-backed API requests return a server error
- the frontend cannot load database-backed data
- Render logs show a database connection or authentication error

The exact HTTP status depends on where the database failure occurs. A database
problem does not normally result in `404 Not Found`. Check both the health
endpoint and the Render logs instead of relying on one specific HTTP status.

### Step 1: Check Supabase

1. Sign in to the Supabase Dashboard.
2. Select the project `Project 3`.
3. Select `AnimeTracker`.
4. Confirm the hosted database is available.
5. Check for any database warnings or errors.

### Step 2: Check the backend in Render

1. Sign in to Render.
2. Open `anime-manga-tracker-api`.
3. Open Logs.
4. Look for database connection or authentication errors.
5. If the backend failed during startup, check the startup logs for the
   database error.

### Step 3: Check the database configuration

1. In `anime-manga-tracker-api`, open Environment.
2. Confirm the backend database environment variable or variables are present.
3. Confirm the production database configuration has not been accidentally
   removed or changed.
4. If the Supabase database password was recently rotated, confirm the Render
   database configuration was also updated with the new credential.
5. Confirm the backend can reach the database host.

Do not replace production database credentials with local-development
credentials.

### Step 4: Check whether the backend recovered

After correcting the database problem, verify the production backend:

```text
https://anime-manga-tracker-api.onrender.com/actuator/health
```

Expected result after recovery:

```json
{"status":"UP"}
```

If the backend still cannot connect, return to the Render logs and check the
current database error.

### Step 5: Verify a normal API operation

After database connectivity is restored:

1. Open the production frontend.
2. Sign in normally.
3. Perform a normal API operation that requires database access.
4. Confirm the operation succeeds.

If the health endpoint reports `UP` but database-backed API operations still
fail, check the Render logs for the failing request.

## Troubleshooting

### Docker is not running

Start Docker Desktop and wait until it reports that the engine is running.
Then repeat the command.

### Port 8080 or 5432 is already in use

Stop the other local service, or change `API_PORT` or `POSTGRES_PORT` in the
local `.env` file before starting Compose again.

### The API container exits

View its logs:

```bash
docker compose logs api
```

Confirm that `.env` exists and was copied from `.env.example`.

### Tests cannot find Docker

Start Docker Desktop, confirm `docker ps` succeeds, and rerun the tests.

### Gradle cannot run

Confirm `java -version` reports Java 21. On macOS or Linux, also run:

```bash
chmod +x gradlew
```

## Visitor command log

Record every command, its result, and any unclear instruction while testing.

| Command | Result | Notes or error |
| --- | --- | --- |
| `git clone .../Project3.git` |  |  |
| `git clone .../Project3-backend.git` |  |  |
| `cp .env.example .env` |  |  |
| `docker compose up --build` |  |  |
| `curl http://localhost:8080/actuator/health` |  |  |
| `./gradlew clean check` |  |  |
