# Agentic Software Engineering Platform

This workspace contains a Spring Boot engineering backend and a Next.js frontend
for the URL Shortener assessment prototype.

## Local startup

Docker is recommended for the complete stack:

```powershell
Copy-Item .env.example .env
# Replace placeholder passwords and tokens before use.
docker compose up --build
```

Services:

- Frontend: `http://127.0.0.1:3000`
- Backend: `http://127.0.0.1:8080`
- Health: `http://127.0.0.1:8080/actuator/health`
- PostgreSQL: `127.0.0.1:5432`

The Docker setup was generated but was not validated by this host because Docker
was unavailable during implementation.

## Run locally with H2

For a local demo, use Java 21 and Node.js. From the repository root, open two
PowerShell terminals. In the first:

```powershell
cd backend
$env:JAVA_HOME = '<path-to-jdk-21>'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:LOCAL_DATABASE_PATH = Join-Path (Get-Location) 'data\platform'
$env:PLATFORM_API_TOKEN = [guid]::NewGuid().ToString('N')
Write-Host "Local token: $env:PLATFORM_API_TOKEN"
.\mvnw.cmd spring-boot:run
```

In the second terminal, copy the token printed by the first terminal:

```powershell
cd frontend
$env:NEXT_PUBLIC_API_BASE_URL = 'http://127.0.0.1:8080'
$env:NEXT_PUBLIC_OPERATOR_TOKEN = '<same-token-from-first-terminal>'
npm ci
npm run dev
```

Open `http://localhost:3000`. This is a trusted-local demo: the browser token is
visible to the client and should not be used for production. Do not commit the
token or the local database. To analyze a project, register a readable local
repository path, not a remote Git URL.

On the Workflows page, start a workflow using a requirement ID. If no plan exists,
the UI prepares one first. The workflow records state and events but does not
automatically implement or test the requirement.

## Run without Docker using PostgreSQL

Backend:

```powershell
cd backend
$env:JAVA_HOME = '<path-to-jdk-21>'
$env:PLATFORM_DATABASE_URL = 'jdbc:postgresql://localhost:5432/agentic_platform_db'
$env:PLATFORM_DATABASE_USERNAME = '<database-user>'
$env:PLATFORM_DATABASE_PASSWORD = '<database-password>'
$env:PLATFORM_API_TOKEN = '<random-32-character-token>'
.\mvnw.cmd spring-boot:run
```

Frontend:

```powershell
cd frontend
Copy-Item .env.local.example .env.local
npm install
npm run dev
```

## Validation

```powershell
cd backend
.\mvnw.cmd test

cd ..\frontend
npm run lint
npm run build
```

The backend test suite currently uses H2. PostgreSQL compatibility and Docker
startup require separate validation in an environment with PostgreSQL/Docker.
